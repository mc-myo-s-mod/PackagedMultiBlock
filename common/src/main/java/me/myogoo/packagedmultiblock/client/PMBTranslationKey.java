package me.myogoo.packagedmultiblock.client;

public enum PMBTranslationKey {
    ;

    public enum Block implements PMBTranslateKey {
        MULTIBLOCK_PACKAGER("block.packagedmultiblock.multiblock_packager");

        private final String key;

        Block(String key) {
            this.key = key;
        }

        @Override
        public String key() {
            return key;
        }
    }

    public enum Item implements PMBTranslateKey {
        MULTIBLOCK_PACKAGER("item.packagedmultiblock.multiblock_packager"),
        PACKAGE("item.packagedmultiblock.package"),
        PACKAGE_NAMED("item.packagedmultiblock.package.named");

        private final String key;

        Item(String key) {
            this.key = key;
        }

        @Override
        public String key() {
            return key;
        }
    }

    public enum Recipe implements PMBTranslateKey {
        MULTIBLOCK("recipe.packagedmultiblock.multiblock"),
        MULTIBLOCK_SHORT("recipe.packagedmultiblock.multiblock.short");

        private final String key;

        Recipe(String key) {
            this.key = key;
        }

        @Override
        public String key() {
            return key;
        }
    }

    public enum Tooltip implements PMBTranslateKey {
        PACKAGE_DISPLAY("tooltip.packagedmultiblock.package.display"),
        PACKAGE_RECIPE("tooltip.packagedmultiblock.package.recipe"),
        PACKAGE_BUNDLE("tooltip.packagedmultiblock.package.bundle"),
        PACKAGE_UNPACK("tooltip.packagedmultiblock.package.unpack"),
        PACKAGE_EMPTY("tooltip.packagedmultiblock.package.empty");

        private final String key;

        Tooltip(String key) {
            this.key = key;
        }

        @Override
        public String key() {
            return key;
        }
    }

    public enum Message implements PMBTranslateKey {
        CONVERTED("message.packagedmultiblock.converted"),
        INVALID_PACKAGE("message.packagedmultiblock.invalid_package"),
        NO_MATCHING_MULTIBLOCK("message.packagedmultiblock.no_matching_multiblock");

        private final String key;

        Message(String key) {
            this.key = key;
        }

        @Override
        public String key() {
            return key;
        }
    }
}
