package com.captureanywhere.hub.domain.model;

/** A capture of the database, with the last answer given for it. */
public record StoredCapture(Capture capture, SyncResult result) {
}
