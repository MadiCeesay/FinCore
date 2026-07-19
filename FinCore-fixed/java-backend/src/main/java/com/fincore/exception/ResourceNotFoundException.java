package com.fincore.exception;

/** Thrown when a requested resource does not exist. */
public class ResourceNotFoundException extends FincoreException {
    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " not found with id: " + id, "RESOURCE_NOT_FOUND");
    }
}
