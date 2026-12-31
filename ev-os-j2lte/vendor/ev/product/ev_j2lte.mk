# E.V. OS product additions for the j2lte LineageOS 19.1 product.
PRODUCT_SOONG_NAMESPACES += \
    vendor/ev/apps/EVModeManager

# E.V. Home is the intended HOME surface. This removes the stock Lineage
# launcher from the product package list when included after device.mk.
PRODUCT_PACKAGES -= Trebuchet
PRODUCT_PACKAGES += \
    EVModeManager
