package org.aspose.psd.helpers;

public final class ResourceItem {
    public final short resourceId;
    public final String name;
    public final byte[] data;

    public ResourceItem(short resourceId, String name, byte[] data) {
        this.resourceId = resourceId;
        this.name = name;
        this.data = data;
    }
}