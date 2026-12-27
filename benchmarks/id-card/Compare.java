import com.a02.boot.framework.core.validation.IdCardValidator;
import com.a02.boot.framework.core.validation.Original;
import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public class Compare {
    static final Original old = new Original();
    static final IdCardValidator candidate = new IdCardValidator();
    static final ThreadMXBean bean = (ThreadMXBean) ManagementFactory.getThreadMXBean();
    static final long thread = Thread.currentThread().getId();
    static final int[] weights = {7,9,10,5,8,4,2,1,6,3,7,9,10,5,8,4,2};
    static int checks;
    static volatile int sink;

    static void check(String s) {
        if (old.isValid(s,null) != candidate.isValid(s,null)) {
            throw new AssertionError("Mismatch at sample " + checks);
        }
        checks++;
    }

    static void fill(char[] digits, int index, int n) {
        digits[index] = (char) ('0' + n / 10);
        digits[index + 1] = (char) ('0' + n % 10);
    }

    static void finish(char[] digits) {
        int sum = 0;
        for (int i = 0; i < 17; i++) sum += weights[i] * (digits[i] - '0');
        digits[17] = "10X98765432".charAt(sum % 11);
    }

    static void compare() {
        check(null);
        for (int len = 0; len <= 32; len++) check("9".repeat(len));
        for (String sample : new String[]{"990000000101001", "99000020010101001X"}) {
            char[] v = sample.toCharArray();
            for (int i = 0; i < v.length; i++) {
                for (int c = 0; c <= Character.MAX_VALUE; c++) {
                    v[i] = (char) c;
                    check(new String(v));
                }
                v[i] = sample.charAt(i);
            }
        }
        char[] full = "99000020010101001X".toCharArray();
        char[] shortForm = "990000000101001".toCharArray();
        for (int n = 0; n < 10000; n++) {
            fill(full, 10, n / 100);
            fill(full, 12, n % 100);
            finish(full);
            check(new String(full));
            fill(shortForm, 8, n / 100);
            fill(shortForm, 10, n % 100);
            check(new String(shortForm));
        }
        for (int year = 0; year < 10000; year++) {
            fill(full, 6, year / 100);
            fill(full, 8, year % 100);
            fill(full, 10, 1);
            fill(full, 12, 1);
            finish(full);
            check(new String(full));
        }
        System.out.println("Compared " + checks + " inputs, zero differences.");
    }

    static String[] sample(int mode) {
        String[] values = new String[10000];
        Random rng = new Random(20261227);
        for (int i = 0; i < values.length; i++) {
            boolean full = mode == 18 || (mode == 0 && i % 2 == 0);
            char[] v = (full ? "99000020010101001X" : "990000000101001").toCharArray();
            for (int j=2; j<6; j++) v[j]=(char)('0'+rng.nextInt(10));
            int m = full ? 10 : 8;
            fill(v, m-2, rng.nextInt(100));
            fill(v, m, 1+rng.nextInt(12));
            fill(v, m+2, 1+rng.nextInt(28));
            if (full) finish(v);
            if (mode == 0 && i % 5 == 0) v[rng.nextInt(v.length)] = '?';
            values[i] = new String(v);
            check(values[i]);
        }
        return values;
    }

    static int run(String[] data, boolean current) {
        int valid = 0;
        if (current) {
            for (String value : data) if (candidate.isValid(value, null)) valid++;
        } else {
            for (String value : data) if (old.isValid(value, null)) valid++;
        }
        return valid;
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            compare();
            return;
        }
        int mode = Integer.parseInt(args[0]);
        String[] data = sample(mode);
        long[][] ns = new long[2][21], bytes = new long[2][21];
        for (int round = -30; round < 21; round++) {
            for (int j = 0; j < 2; j++) {
                int k = (round + j) & 1;
                long mem = bean.getThreadAllocatedBytes(thread);
                long t = System.nanoTime();
                int n = run(data, k == 1);
                long elapsed = System.nanoTime() - t;
                long used = bean.getThreadAllocatedBytes(thread) - mem;
                sink = n;
                if (n != (mode==0?8000:10000)) throw new AssertionError(n);
                if (round >= 0) {
                    ns[k][round] = elapsed;
                    bytes[k][round] = used;
                }
            }
        }
        for(int k=0;k<2;k++) {
            Arrays.sort(ns[k]);
            Arrays.sort(bytes[k]);
        }
        System.out.printf(Locale.ROOT,"%s,%d,%d,%d,%d,%d%n", System.getProperty("java.version"),
                mode, ns[0][10], ns[1][10], bytes[0][10], bytes[1][10]);
    }
}
