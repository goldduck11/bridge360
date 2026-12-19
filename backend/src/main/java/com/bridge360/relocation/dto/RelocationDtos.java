package com.bridge360.relocation.dto;

import com.bridge360.relocation.model.RelocationItem;

public final class RelocationDtos {
    private RelocationDtos() {}

    public record RelocationItemResponse(long id, String itemName, boolean completed) {
        public static RelocationItemResponse from(RelocationItem item) {
            return new RelocationItemResponse(item.getId(), item.getItemName(), item.isCompleted());
        }
    }

    public record UpdateRelocationItemRequest(Boolean completed) {
    }
}