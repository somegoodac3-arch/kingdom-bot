# E.V. OS product additions for the j2lte LineageOS 19.1 product.
# Include this makefile from the device product makefile after the base product is defined.
PRODUCT_PACKAGES += \
    EVModeManager

PRODUCT_COPY_FILES += \
    vendor/ev/permissions/privapp-permissions-org.ev.os.manager.xml:$(TARGET_COPY_OUT_PRODUCT)/etc/permissions/privapp-permissions-org.ev.os.manager.xml
