/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/** Why an archive could not be unpacked, told apart so the player is told what to do about it. */
public final class AgvnUnpackException extends Exception {
    public enum Reason {
        /** The archive is locked and no password was given yet. */
        NEED_PASSWORD,
        WRONG_PASSWORD,
        /** {@link #detail}: the name of the part that is not there. */
        MISSING_PART,
        /** {@link #bytes}: how much more room is needed. */
        NO_SPACE,
        /** A broken or half-downloaded archive; {@link #detail}: the file that failed its check, or null. */
        DAMAGED,
        /** Packed in a way neither Java's readers nor 7-Zip can read, or needing more memory than the phone gives. */
        UNSUPPORTED_METHOD,
        /** Not a ZIP, 7z, RAR, TAR or ISO at all. */
        NOT_ARCHIVE,
        /** The game folder could not be written; {@link #detail}: the file or folder. */
        CANNOT_WRITE,
        CANCELLED
    }

    public final Reason reason;
    public final String detail;
    public final long bytes;
    /** NO_SPACE before anything was unpacked: the bytes of all files, and of the biggest one. 0: not known. */
    long total, largest;
    /** NO_SPACE: it fits when each archive of the set is deleted once it is unpacked ({@link AgvnUnpackSpent}). */
    boolean fitsDeleting;
    /** With that: how many archives the set has as far as they are here, and the name of the last. */
    int archives;
    String lastArchive;
    /** What is unpacked was kept, its archives are deleted: the next unpacking goes on from there. */
    boolean kept;

    public AgvnUnpackException(Reason reason, String detail, long bytes, Throwable cause) {
        super(reason + (detail != null ? ": " + detail : ""), cause);
        this.reason = reason;
        this.detail = detail;
        this.bytes = bytes;
    }

    public AgvnUnpackException(Reason reason, String detail) {
        this(reason, detail, 0, null);
    }

    public AgvnUnpackException(Reason reason) {
        this(reason, null, 0, null);
    }
}
