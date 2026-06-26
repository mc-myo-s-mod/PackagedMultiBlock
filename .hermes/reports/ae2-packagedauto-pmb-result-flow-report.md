# AE2 / PackagedAuto / PackagedMultiBlock 결과값 처리 조사 리포트

- 작성 시각: 2026-06-26 09:32:40 KST
- 대상 프로젝트: `/mnt/f/intelliJ/Minecraft/PackagedMultiBlock`
- 관련 소스:
  - AE2: `/mnt/f/intelliJ/Minecraft/fork/Applied-Energistics-2_1_21_1`
  - PackagedAuto: `/mnt/f/intelliJ/Minecraft/_deps/PackagedAuto-1.21-src`
  - PackagedMultiBlock: `/mnt/f/intelliJ/Minecraft/PackagedMultiBlock`
- 목적:
  1. AE2가 자동조합 결과값을 어떻게 “완료 처리”하는지 확인
  2. PackagedAuto가 인코딩 패턴의 결과값을 어떻게 생성/노출하는지 확인
  3. PackagedMultiBlock의 MultiBlockPackager가 결과값을 어떻게 생성/ME에 반환하는지 확인
  4. 현재 PMB return value 실패 가능 지점을 코드 근거로 정리

---

## 0. 요약 결론

AE2 자동조합은 “기계가 결과를 만들었다”는 사실을 별도 이벤트로 받지 않는다. 대신 결과물이 **AE 네트워크 storage에 insert**될 때, 네트워크에 최우선으로 mount된 `CraftingServiceStorage`가 insert를 가로채고 각 CPU의 `waitingFor`와 `AEKey`를 exact match하여 완료 처리한다.

따라서 PMB가 지켜야 할 핵심 계약은 다음이다.

```text
AE2가 IPatternDetails#getOutputs()에서 본 AEKey
== pushPattern 성공 후 CPU waitingFor에 들어간 AEKey
== MultiBlockPackager가 실제 output slot에 넣는 ItemStack의 AEItemKey
== AEMultiBlockPackager가 MEStorage.insert로 반환하는 AEItemKey
```

PackagedAuto 원본에서 “결과값”은 두 종류다.

```text
IPackagePattern#getOutput()
  = packagedauto:package 아이템
  = RECIPE + PACKAGE_INDEX를 가진 중간 패키지

IPackageRecipeInfo#getOutputs()
  = 실제 레시피 최종 산출물
```

PMB는 PackagedAuto의 `RecipeCraftingPatternDetails`를 PMB용 `PMBRecipeCraftingPatternDetails`로 치환해서, AE2가 실제 recipe output 대신 `packagedmultiblock:package`를 output으로 보게 만든다.

현재 PMB 구현은 `a190ff7` 이후 AE2가 기대한 exact PMB package ItemStack을 `pushPattern → acceptNetworkPackages → tryConvert`까지 전달하도록 보완되어 있다. 다만 여전히 중요한 위험 지점이 남아 있다.

가장 큰 위험은 다음이다.

```text
MultiBlockPackagerBlockEntity.acceptNetworkPackages(...)
  -> input package들을 받은 뒤 tryConvert()를 호출
  -> 하지만 tryConvert()가 실제 output을 만들었는지 확인하지 않고 true 반환
```

따라서 FE 부족, output slot 막힘, recipe selection 실패, ME insert 지연 같은 경우에도 AE2의 `pushPattern()`은 true가 되어 CPU가 waitingFor를 잡았는데 실제 결과 package가 ME로 돌아오지 않는 상태가 될 수 있다.

---

## 1. AE2가 자동조합 결과값을 처리하는 방법

### 1.1 패턴 출력 정의: `IPatternDetails#getOutputs()`

파일:

```text
/mnt/f/intelliJ/Minecraft/fork/Applied-Energistics-2_1_21_1/src/main/java/appeng/api/crafting/IPatternDetails.java
```

핵심:

```java
default GenericStack getPrimaryOutput() {
    return getOutputs().get(0);
}

List<GenericStack> getOutputs();
```

`getOutputs()`는 단순 표시용이 아니라 AE2 crafting simulation, CPU waitingFor, 완료 판정에 직접 쓰인다.

### 1.2 패턴 push 성공 후 waitingFor 생성

파일:

```text
appeng/crafting/execution/CraftingCpuHelper.java
appeng/crafting/execution/CraftingCpuLogic.java
```

흐름:

1. CPU가 패턴 입력을 확보한다.
2. `CraftingCpuHelper.extractPatternInputs(...)`가 패턴 입력을 추출한다.
3. 같은 메서드에서 `details.getOutputs()`를 `expectedOutputs`에 추가한다.
4. `CraftingCpuLogic.executeCrafting(...)`가 provider의 `pushPattern(...)`을 호출한다.
5. `pushPattern(...)`이 true를 반환하면 `expectedOutputs`가 `job.waitingFor`에 들어간다.

핵심 코드 구조:

```java
for (var output : details.getOutputs()) {
    expectedOutputs.add(output.what(), output.amount());
}

if (provider.pushPattern(details, craftingContainer)) {
    for (var expectedOutput : expectedOutputs) {
        job.waitingFor.insert(expectedOutput.getKey(), expectedOutput.getLongValue(), Actionable.MODULATE);
    }
}
```

의미:

```text
pushPattern true == 기계/제공자가 이 패턴 1회분을 실제로 접수했다
AE2는 그 순간부터 getOutputs()의 결과물을 기다린다
```

### 1.3 결과물 반환 판정: MEStorage insert interception

파일:

```text
appeng/me/service/CraftingService.java
appeng/me/service/helpers/CraftingServiceStorage.java
appeng/me/storage/NetworkStorage.java
appeng/crafting/execution/CraftingCpuLogic.java
```

`CraftingService`는 `CraftingServiceStorage`를 global storage provider로 등록한다. 이 storage는 priority `Integer.MAX_VALUE`로 mount되고, `insert(...)`를 CPU로 전달한다.

핵심 구조:

```java
// CraftingServiceStorage
public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
    return craftingService.insertIntoCpus(what, amount, mode);
}

mounts.mount(inventory, Integer.MAX_VALUE);
```

```java
// CraftingService
public long insertIntoCpus(AEKey what, long amount, Actionable type) {
    long inserted = 0;
    for (var cpu : this.craftingCPUClusters) {
        inserted += cpu.craftingLogic.insert(what, amount - inserted, type);
    }
    return inserted;
}
```

```java
// CraftingCpuLogic.insert
var waitingFor = job.waitingFor.extract(what, amount, Actionable.SIMULATE);
if (waitingFor <= 0) {
    return 0;
}

if (type == Actionable.MODULATE) {
    job.waitingFor.extract(what, amount, Actionable.MODULATE);
}
```

즉 AE2는 결과물을 다음 기준으로 받는다.

```text
ME 네트워크에 insert된 AEKey가 job.waitingFor 안에 있으면 받음
없으면 받지 않음
```

여기서 `AEKey`는 item + components를 포함하는 identity다. PMB package의 `RECIPE`, `PACKAGE_INDEX`, `MULTIBLOCK_ID` 컴포넌트가 다르면 다른 key다.

### 1.4 final output 처리

`CraftingCpuLogic.insert(...)`는 들어온 key가 job의 final output과 같으면 `CraftingLink.insert(...)`를 통해 requester에게 전달하고 `remainingAmount`를 줄인다.

```text
what matches finalOutput
  -> CraftingLink.insert(...)
  -> ICraftingRequester.insertCraftedItems(...)
  -> remainingAmount 감소
  -> 0 이하이면 finishJob(true)
```

중간 산출물이라면 CPU 내부 inventory로 들어가 후속 패턴에 사용된다.

### 1.5 addon 계약

PMB 같은 addon은 다음을 반드시 지켜야 한다.

1. `IPatternDetails#getOutputs()`가 실제 반환될 `AEKey`와 exact match여야 한다.
2. `pushPattern(...)` true는 실제로 결과를 만들 수 있는 상태에서만 반환해야 한다.
3. 결과물은 반드시 `grid.getStorageService().getInventory().insert(...)` 또는 그 wrapper인 `StorageHelper.poweredInsert(...)` 경로로 ME 네트워크에 들어가야 한다.
4. 결과를 외부 inventory/cell에 직접 넣어 interception을 우회하면 CPU는 완료 처리하지 못한다.
5. `getOutputs()`의 byproduct도 waitingFor에 들어가므로, 선언한 output은 모두 실제 반환해야 한다.

---

## 2. PackagedAuto에서 인코딩 패턴의 결과값을 내는 방법

### 2.1 PackagedAuto 결과값의 두 계층

파일:

```text
/mnt/f/intelliJ/Minecraft/_deps/PackagedAuto-1.21-src/thelm/packagedauto/api/IPackageRecipeInfo.java
/mnt/f/intelliJ/Minecraft/_deps/PackagedAuto-1.21-src/thelm/packagedauto/api/IPackagePattern.java
```

PackagedAuto는 recipe와 package pattern의 output을 분리한다.

```text
IPackageRecipeInfo#getOutputs()
  = 실제 recipe output
  = 완성품, 처리 결과물

IPackagePattern#getOutput()
  = packagedauto:package
  = 특정 recipe + package index를 담은 중간 package item
```

### 2.2 package item 생성

파일:

```text
thelm/packagedauto/util/PackagePattern.java
thelm/packagedauto/item/PackageItem.java
```

`PackagePattern`은 recipe input을 9개 단위로 나누고, 각 index마다 package output을 만든다.

```java
output = PackageItem.makePackage(recipeInfo, index);
```

`PackageItem.makePackage(recipeInfo, index)`는 다음을 수행한다.

```text
PackagedAutoItems.PACKAGE.toStack()
  + PackagedAutoDataComponents.RECIPE
  + PackagedAutoDataComponents.PACKAGE_INDEX
```

따라서 PackagedAuto package는 “완제품”이 아니라 recipe identity와 package index를 들고 있는 중간재다.

### 2.3 Encoder에서 보이는 출력

파일:

```text
thelm/packagedauto/inventory/EncoderPatternItemHandler.java
thelm/packagedauto/block/entity/EncoderBlockEntity.java
```

Encoder는 두 종류 출력을 보여준다.

```text
출력 슬롯 81-89
  = info.getOutputs()
  = recipe 최종 결과물 표시

패턴 슬롯 90-98
  = info.getPatterns().map(pattern.getOutput())
  = 실제 package item 패턴 결과 표시
```

Recipe Holder에는 `PackagedAutoDataComponents.RECIPE_LIST`로 recipe info 목록이 저장된다.

### 2.4 AE2 pattern decoder

파일:

```text
thelm/packagedauto/integration/appeng/recipe/PackagePatternDetailsDecoder.java
```

PackagedAuto는 package item에 붙은 `PATTERN_TYPE`에 따라 AE2 pattern details를 복원한다.

```text
PATTERN_TYPE.PACKAGE
  -> PackageCraftingPatternDetails
  -> 원재료/입력 -> packagedauto:package

PATTERN_TYPE.RECIPE
  -> RecipeCraftingPatternDetails
  -> packagedauto:package들 -> recipe.getOutputs()

PATTERN_TYPE.DIRECT
  -> DirectCraftingPatternDetails
  -> 원재료 -> recipe.getOutputs()
```

주의:

```text
PATTERN_TYPE은 실제 결과 package item에 항상 붙는 값이 아니라,
AE2 encoded pattern definition을 판별하기 위한 component다.
```

### 2.5 AE2에 노출되는 세 패턴

#### A. `PackageCraftingPatternDetails`

의미:

```text
원재료 -> packagedauto:package
```

출력:

```text
pattern.getOutput()
```

#### B. `RecipeCraftingPatternDetails`

의미:

```text
packagedauto:package들 -> recipe 최종 결과물
```

입력:

```text
recipe.getPatterns().map(IPackagePattern::getOutput)
```

출력:

```text
recipe.getOutputs()
```

#### C. `DirectCraftingPatternDetails`

의미:

```text
원재료 -> recipe 최종 결과물
```

출력:

```text
recipe.getOutputs()
```

### 2.6 PackagedAuto AE provider 동작

파일:

```text
thelm/packagedauto/integration/appeng/blockentity/AEPackagerBlockEntity.java
thelm/packagedauto/integration/appeng/blockentity/AEPackagingProviderBlockEntity.java
```

`AEPackagerBlockEntity`:

```text
getAvailablePatterns()
  -> IPackagePattern을 PackageCraftingPatternDetails로 제공

pushPattern(PackageCraftingPatternDetails)
  -> currentPattern = pattern.pattern
  -> 입력을 packager slot에 넣음
  -> PackagerBlockEntity.finishProcess()
  -> currentPattern.getOutput() package를 output slot에 생성
  -> ME에 삽입
```

`AEPackagingProviderBlockEntity`:

```text
provideDirect
  -> DirectCraftingPatternDetails

providePackaging
  -> PackageCraftingPatternDetails

provideUnpackaging
  -> RecipeCraftingPatternDetails
```

`sendPackaging()`은 `currentPattern.getOutput()`을 ME storage에 직접 insert한다. 즉 packaging provider의 packaging mode는 실제 packager 없이 package item을 ME에 생성한다.

---

## 3. PackagedMultiBlock에서 결과값을 내는 방법

### 3.1 PMB package item 구조

파일:

```text
src/main/java/me/myogoo/packagedmultiblock/PMBPackageItem.java
src/main/java/me/myogoo/packagedmultiblock/PMBDataComponents.java
```

PMB package는 `PMBItems.PACKAGE` 아이템에 다음 component를 붙인다.

```text
PackagedAutoDataComponents.RECIPE
PackagedAutoDataComponents.PACKAGE_INDEX
PMBDataComponents.MULTIBLOCK_ID (optional)
```

`MULTIBLOCK_ID`도 AE item key identity의 일부가 될 수 있으므로 중요하다.

### 3.2 AE2에 PMB output을 노출하는 wrapper

파일:

```text
src/main/java/me/myogoo/packagedmultiblock/PMBRecipeCraftingPatternDetails.java
```

PMB는 PackagedAuto의 `RecipeCraftingPatternDetails`를 상속하되, output만 PMB package로 바꾼다.

```java
ResourceLocation multiblockId = MultiBlockPackagerBlockEntity.resolveMultiblockId(level, recipe).orElse(null);
pmbOutput = PMBPackageItem.makePackage(recipe, 0, multiblockId);
pmbOutputs = List.of(GenericStack.fromItemStack(pmbOutput));

@Override
public List<GenericStack> getOutputs() {
    return pmbOutputs;
}

public ItemStack getOutputPackage() {
    return pmbOutput.copy();
}
```

의미:

```text
AE2가 이 recipe를 craft하면 실제 recipe output이 아니라 PMB package를 기다리게 된다.
```

### 3.3 PackagedAuto decoder / available pattern 치환

파일:

```text
src/main/java/me/myogoo/packagedmultiblock/mixin/PackagePatternDetailsDecoderMultiBlockMixin.java
src/main/java/me/myogoo/packagedmultiblock/mixin/AEPackagingProviderMultiBlockPackagerMixin.java
```

치환 조건:

```text
PATTERN_TYPE == RECIPE
recipe != null
recipe.isCraftable()
recipe.getRecipeType().getName() == MultiBlockPackageRecipeType.NAME
```

이 조건이면 원래 `RecipeCraftingPatternDetails` 대신 `PMBRecipeCraftingPatternDetails`를 반환한다.

또한 packaging provider가 제공하는 available pattern 목록에서도 PMB multiblock recipe의 `RecipeCraftingPatternDetails`를 PMB wrapper로 교체한다.

### 3.4 AE2 pushPattern에서 MultiBlockPackager로 전달

파일:

```text
src/main/java/me/myogoo/packagedmultiblock/mixin/AEPackagingProviderMultiBlockPackagerMixin.java
src/main/java/me/myogoo/packagedmultiblock/PMBPackageTransferHelper.java
```

PMB용 `pushPattern` intercept는 다음을 전달한다.

```text
pmbDetails.recipe
pmbDetails.getPackageInputs()
pmbDetails.getOutputPackage()
```

`getPackageInputs()`는 다음이다.

```java
recipe.getPatterns().stream()
    .map(IPackagePattern::getOutput)
    .toList();
```

즉 원재료가 아니라 PackagedAuto package 조각들이 MultiBlockPackager input으로 들어간다.

`getOutputPackage()`는 AE2가 `getOutputs()`에서 본 exact PMB package stack이다.

### 3.5 MultiBlockPackager 수신과 변환

파일:

```text
src/main/java/me/myogoo/packagedmultiblock/MultiBlockPackagerBlockEntity.java
```

확인한 핵심 라인:

```java
// acceptNetworkPackages, lines 204-225
networkRecipe = recipe;
networkResult = resultStack.copy();
networkResult.setCount(1);
receivingNetworkPackages = true;
...
tryConvert();
setChanged();
return true;
```

```java
// tryConvert, lines 73-115
if (selection == null || energyStorage.getEnergyStored() < energyUsage) {
    return;
}

ItemStack result = networkResult.isEmpty()
        ? PMBPackageItem.makePackage(selection.recipe(), 0, selection.multiblockId())
        : networkResult.copy();

if (!output.isEmpty()) {
    if (!ItemStack.isSameItemSameComponents(output, result) || output.getCount() >= output.getMaxStackSize()) {
        return;
    }
}

if (output.isEmpty()) {
    itemHandler.setStackInSlot(OUTPUT_SLOT, result);
} else {
    output.grow(1);
    itemHandler.setStackInSlot(OUTPUT_SLOT, output);
}

// input package 소비, energy 소비
networkRecipe = null;
networkResult = ItemStack.EMPTY;
```

의미:

```text
AE2 network path:
  AE2가 기다리는 exact PMB package stack을 networkResult로 보관
  tryConvert에서 재생성하지 않고 networkResult.copy()를 output slot에 넣음

수동/로컬 path:
  networkResult가 없으므로 PMBPackageItem.makePackage(...)로 결과를 재생성
```

### 3.6 AEMultiBlockPackager의 ME 반환

파일:

```text
src/main/java/me/myogoo/packagedmultiblock/AEMultiBlockPackagerBlockEntity.java
```

확인한 핵심 라인:

```java
// ejectOutputToME, lines 154-174
ItemStack output = itemHandler.getStackInSlot(OUTPUT_SLOT);
AEItemKey key = AEItemKey.of(output);
int count = output.getCount();
int inserted = (int) StorageHelper.poweredInsert(energyService, inventory, key, count, source, Actionable.MODULATE);

if (inserted == count) {
    itemHandler.setStackInSlot(OUTPUT_SLOT, ItemStack.EMPTY);
} else if (inserted > 0) {
    itemHandler.setStackInSlot(OUTPUT_SLOT, key.toStack(count - inserted));
}
```

`inventory`는 `grid.getStorageService().getInventory()`이므로 AE2의 `CraftingServiceStorage` interception 경로를 탄다.

---

## 4. 현재 PMB return value 실패 가능 지점

### 위험 1. `acceptNetworkPackages()`가 변환 성공 여부와 무관하게 true 반환

현재 코드:

```java
tryConvert();
setChanged();
return true;
```

하지만 `tryConvert()`는 void이며 실패 사유를 반환하지 않는다.

`tryConvert()`가 조용히 return할 수 있는 조건:

```text
selection == null
energyStorage.getEnergyStored() < energyUsage
output slot에 다른 component의 item 존재
output slot full
```

그럼에도 `acceptNetworkPackages()`는 true를 반환한다. 이 경우 AE2 provider의 `pushPattern()`도 true가 되고, AE2 CPU는 `getOutputs()`를 `waitingFor`에 넣는다. 하지만 실제 PMB package가 output slot/ME로 돌아오지 않아 자동조합이 멈출 수 있다.

이 지점이 현재 코드상 가장 유력한 “AE2가 return value를 못 잡는 것처럼 보이는” 원인 후보 중 하나다. 엄밀히 말하면 AE2가 못 잡는 게 아니라, PMB가 push 성공을 먼저 선언하고 결과를 아직 만들지 못한 상태일 수 있다.

### 위험 2. output slot blocked / FE 부족 / ME insert 지연

`tryConvert()`는 FE가 부족하면 결과를 만들지 않는다.

```java
if (selection == null || energyStorage.getEnergyStored() < energyUsage) {
    return;
}
```

output slot이 막혀도 결과를 만들지 않는다.

```java
if (!ItemStack.isSameItemSameComponents(output, result) || output.getCount() >= output.getMaxStackSize()) {
    return;
}
```

AE2 입장에서는 `pushPattern true` 이후 return을 기다리는 상태가 된다.

### 위험 3. `selection`이 성립하지 않을 가능성

`acceptNetworkPackages()`는 input package를 넣고 `networkRecipe`를 세팅한다. 그러나 실제 `getRecipeSelection()`이 어떤 조건으로 selection을 만들고, `findInputSlots(recipe)`가 package index를 모두 찾는지에 따라 실패할 수 있다.

특히 recipe pattern 수가 9개를 넘거나, package index가 빠졌거나, package의 recipe equality가 맞지 않으면 selection이 없다.

### 위험 4. partial insertion 상태

`canAcceptAll(packageStacks)`로 사전 시뮬레이션을 하지만, 실제 삽입 중 `remainder`가 생기면 false를 반환한다.

```java
for (ItemStack stack : packageStacks) {
    ItemStack remainder = insertInputPackage(stack.copy(), false);
    if (!remainder.isEmpty()) {
        return false;
    }
}
```

이 경우 이전 stack 일부가 이미 들어갔을 가능성이 있다. 또한 `networkRecipe`와 `networkResult`가 설정된 뒤라 상태 정리가 애매할 수 있다.

### 위험 5. non-network path에서 component 재계산

AE2 network path는 `networkResult`를 사용하므로 exact key 보존이 된다.

하지만 수동/로컬 path는 다음을 사용한다.

```java
PMBPackageItem.makePackage(selection.recipe(), 0, selection.multiblockId())
```

`resolveMultiblockId`나 recipe identity가 달라지면 `MULTIBLOCK_ID` component 차이로 다른 key가 될 수 있다. AE2 push 경로에서는 완화됐지만, 혼합 경로에서는 여전히 주의가 필요하다.

### 위험 6. `sendPackaging` redirect 경로는 exact resultStack을 전달하지 않음

PMB에는 `sendPackaging()` HEAD mixin도 있다. 이 경로는 `currentPattern.getOutput()`을 adjacent MultiBlockPackager로 옮기는 보조 경로에 가깝고, `resultStack`을 전달하는 `acceptNetworkPackages(recipe, stacks, resultStack)` 경로가 아니다.

따라서 AE2 exact output 보존 경로와 같은 의미로 보면 안 된다.

---

## 5. 권장 후속 조사 / 수정 방향

이번 요청은 조사 리포트이므로 코드는 수정하지 않았다. 다만 다음 수정 후보는 명확하다.

### 5.1 `tryConvert()`를 성공 여부 반환형으로 바꾸기

현재:

```java
public void tryConvert()
```

권장:

```java
public boolean tryConvert()
```

그리고 `acceptNetworkPackages()`는 실제 변환 성공일 때만 true를 반환해야 한다.

```text
network package 수신 성공
+ input package 삽입 성공
+ result output slot 생성 성공
= true

그 외 FE 부족/output 막힘/selection 실패
= false
```

이렇게 해야 AE2 `pushPattern true`와 “결과가 실제로 생성되어 나중에 ME로 반환될 수 있음”이 같은 의미가 된다.

### 5.2 AE2 push 전에 MultiBlockPackager 준비 상태 검사 강화

`acceptNetworkPackages()`는 현재 input 수용만 검사한다. 여기에 다음을 포함해야 한다.

```text
- networkRecipe 기준 selection이 만들어지는지
- FE가 충분한지 또는 AE push 시 ME energy로 FE 보충이 즉시 가능한지
- output slot이 비어 있거나 exact same component stack인지
- output stack count가 max 미만인지
```

### 5.3 진단 로그 추가 위치

런타임에서 정확히 확인하려면 다음 위치에 prefix 로그를 찍는 것이 좋다.

```text
[PMB-AE2] PMBRecipeCraftingPatternDetails#getOutputs
  - pmbOutput item id / components / count

[PMB-AE2] AEPackagingProviderMultiBlockPackagerMixin#pushPattern
  - details output package
  - package input list
  - adjacent packager found 여부
  - acceptNetworkPackages result

[PMB-AE2] MultiBlockPackagerBlockEntity#acceptNetworkPackages
  - recipe id/type
  - networkResult components
  - canAcceptAll result
  - insertion result

[PMB-AE2] MultiBlockPackagerBlockEntity#tryConvert
  - selection null 여부
  - energy 현재/필요
  - output slot 상태
  - result components
  - 실제 output 생성 여부

[PMB-AE2] AEMultiBlockPackagerBlockEntity#ejectOutputToME
  - AE node active
  - output AEItemKey
  - poweredInsert inserted/count
```

이 로그가 있으면 “AE2가 못 잡는지”, “PMB가 결과를 안 만들었는지”, “ME insert가 실패했는지”를 한 번에 분리할 수 있다.

---

## 6. 분업 결과

```text
조사 A — AE2 자동조합 완료 처리
  - getOutputs -> expectedOutputs -> waitingFor -> MEStorage insert interception -> CraftingCpuLogic.insert 경로 확인
  - 결론: AE2는 AEKey exact match로 결과를 받음

조사 B — PackagedAuto 인코딩 패턴 결과값
  - IPackagePattern#getOutput과 IPackageRecipeInfo#getOutputs의 의미 분리 확인
  - 결론: package output은 중간 package item, recipe output은 실제 완제품

조사 C — PackagedMultiBlock 결과 생성/반환
  - PMBRecipeCraftingPatternDetails, pushPattern mixin, acceptNetworkPackages, tryConvert, ejectOutputToME 확인
  - 결론: exact output 전달은 구현되어 있으나 acceptNetworkPackages가 tryConvert 성공 여부를 확인하지 않는 구조적 위험이 큼
```

---

## 7. 최종 판단

현재 코드에서 AE2 return value 문제를 해결하려면, 단순히 output ItemStack을 더 맞추는 것보다 먼저 다음 계약을 맞추는 쪽이 맞다.

```text
AEPackagingProviderMultiBlockPackagerMixin#pushPattern true
  == MultiBlockPackager가 해당 craft 1회분을 실제로 받아서 결과 package를 output slot에 생성했음
```

지금은 이 등식이 보장되지 않는다.

따라서 다음 구현 단계에서는 `tryConvert()` 성공/실패를 반환하게 만들고, `acceptNetworkPackages()`가 그 성공 여부를 반영하도록 바꾸는 것이 가장 작은 수정 후보로 보인다.
