package com.apihub.catalog;

/** Publication workflow. Invalid moves throw IllegalStateException. */
public enum ApiStatus {
    DRAFT, PENDING, PUBLISHED, REJECTED, SUSPENDED;

    ApiStatus submit() { return require(this == DRAFT || this == REJECTED, PENDING); }
    ApiStatus unpublish() { return require(this == PUBLISHED || this == PENDING, DRAFT); }
    ApiStatus decide(boolean approve) { return require(this == PENDING, approve ? PUBLISHED : REJECTED); }
    /** Changing routes or URLs of a reviewed API sends it back for review. */
    ApiStatus changed() { return require(this != SUSPENDED, this == PUBLISHED ? PENDING : this); }

    private ApiStatus require(boolean ok, ApiStatus next) {
        if (!ok) throw new IllegalStateException("Not allowed while the API is " + name().toLowerCase() + ".");
        return next;
    }
}
