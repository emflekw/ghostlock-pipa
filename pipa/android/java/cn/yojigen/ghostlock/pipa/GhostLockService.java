package cn.yojigen.ghostlock.pipa;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

import java.io.RandomAccessFile;
import java.util.Arrays;

/**
 * Runs inside a process spawned by the Shizuku server, as shell (uid 2000,
 * u:r:shell:s0, Seccomp 0).  That context is the only place on an unrooted
 * Android 14 device where gl12 can use perf_event_open for the KASLR and
 * current leaks.
 *
 * Shizuku loads this class with app_process, so it needs a public no-arg
 * constructor and a plain Binder.  UserService is the API 13 replacement for
 * the removed Shizuku#newProcess.
 */
public class GhostLockService extends Binder {

    static final String DESCRIPTOR = "cn.yojigen.ghostlock.pipa.IGhostLock";

    static final int TRANSACTION_run = 1;
    static final int TRANSACTION_writeChunk = 2;

    static final int OK = 0;
    static final int ERR = 1;

    /**
     * Binder transactions share one ~1 MiB buffer per process.  The payloads
     * are written in 64 KiB chunks so the 12 MiB manager APK can also travel
     * through this channel without TransactionTooLargeException.
     */
    static final int CHUNK_SIZE = 64 * 1024;

    public GhostLockService() {
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags)
            throws RemoteException {
        if (code == TRANSACTION_run) {
            data.enforceInterface(DESCRIPTOR);
            String command = data.readString();

            String out;
            int rc;
            try {
                out = runCommand(command);
                rc = OK;
            } catch (Throwable t) {
                out = "ghostlock: " + t;
                rc = ERR;
            }
            return reply(reply, rc, out);
        }

        if (code == TRANSACTION_writeChunk) {
            data.enforceInterface(DESCRIPTOR);
            String path = data.readString();
            long offset = data.readLong();
            byte[] chunk = data.createByteArray();

            String out;
            int rc;
            try {
                try (RandomAccessFile raf = new RandomAccessFile(path, "rw")) {
                    raf.seek(offset);
                    raf.write(chunk);
                }
                out = path + "@" + offset + " +" + chunk.length;
                rc = OK;
            } catch (Throwable t) {
                out = "ghostlock: " + t;
                rc = ERR;
            }
            return reply(reply, rc, out);
        }

        return super.onTransact(code, data, reply, flags);
    }

    private boolean reply(Parcel reply, int rc, String out) {
        if (reply != null) {
            reply.writeNoException();
            reply.writeInt(rc);
            reply.writeString(out);
        }
        return true;
    }

    /**
     * Execute a command with /system/bin/sh.  This process already has shell
     * identity, so no further privilege juggling is needed.
     */
    private String runCommand(String command) throws Exception {
        ProcessBuilder pb = new ProcessBuilder("/system/bin/sh", "-c", command);
        pb.redirectErrorStream(true);
        Process p = pb.start();

        StringBuilder sb = new StringBuilder();
        try (java.io.InputStream in = p.getInputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                sb.append(new String(buf, 0, n));
            }
        }
        p.waitFor();
        return sb.toString();
    }

    /** Client-side handle on the binder Shizuku handed us. */
    static final class Proxy {
        private final IBinder remote;

        Proxy(IBinder remote) {
            this.remote = remote;
        }

        IBinder asBinder() {
            return remote;
        }

        String run(String command) throws RemoteException {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            try {
                data.writeInterfaceToken(DESCRIPTOR);
                data.writeString(command);
                remote.transact(TRANSACTION_run, data, reply, 0);
                reply.readException();
                reply.readInt();
                return reply.readString();
            } finally {
                reply.recycle();
                data.recycle();
            }
        }

        /**
         * Write a file in chunks.  Each transaction carries at most CHUNK_SIZE
         * bytes, so a multi-megabyte payload never trips the binder buffer.
         */
        void writeFile(String path, byte[] bytes) throws RemoteException {
            run("rm -f " + path);
            for (int off = 0; off < bytes.length; off += CHUNK_SIZE) {
                int len = Math.min(CHUNK_SIZE, bytes.length - off);
                writeChunk(path, off, Arrays.copyOfRange(bytes, off, off + len));
            }
        }

        private void writeChunk(String path, long offset, byte[] chunk)
                throws RemoteException {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            try {
                data.writeInterfaceToken(DESCRIPTOR);
                data.writeString(path);
                data.writeLong(offset);
                data.writeByteArray(chunk);
                remote.transact(TRANSACTION_writeChunk, data, reply, 0);
                reply.readException();
                reply.readInt();
                reply.readString();
            } finally {
                reply.recycle();
                data.recycle();
            }
        }
    }
}
