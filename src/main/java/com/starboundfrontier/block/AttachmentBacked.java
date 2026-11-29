package com.starboundfrontier.block;

/**
 * Block entities whose storages are bound to Ad Astra's data attachments. Fabric restores attachments only after the
 * block entity has been constructed, so storages must re-read them once loading completes.
 */
public interface AttachmentBacked {
    void sbf$afterLoad();
}
