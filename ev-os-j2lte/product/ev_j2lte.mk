# E.V. OS product additions for the j2lte LineageOS 19.1 product.
# Include this fragment after the base device/product makefiles.
PRODUCT_SOONG_NAMESPACES += \
    vendor/ev/apps/EVModeManager

# Keep the E.V. HOME activity as the sole HOME candidate so setup can launch
# directly into E.V. Home instead of asking the user to pick Trebuchet.
PRODUCT_PACKAGES -= Trebuchet
PRODUCT_PACKAGES += \
    EVModeManager
