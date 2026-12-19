#define _GNU_SOURCE
#include <errno.h>
#include <linux/perf_event.h>
#include <pthread.h>
#include <sched.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/mman.h>
#include <sys/syscall.h>
#include <time.h>
#include <unistd.h>

struct prec { uint64_t ip, sp, x8, x19, x20, x25; };

static int perf_open(int withregs, int period, int cfg)
{
    struct perf_event_attr pe;
    memset(&pe, 0, sizeof(pe));
    pe.type = PERF_TYPE_SOFTWARE;
    pe.size = sizeof(pe);
    pe.config = cfg;
    pe.sample_period = period;
    pe.sample_type = PERF_SAMPLE_IP | (withregs ? PERF_SAMPLE_REGS_INTR : 0);
    pe.sample_regs_intr = (1ULL << 33) - 1;
    pe.wakeup_events = 64;
    pe.exclude_user = 1;
    pe.exclude_hv = 1;
    pe.disabled = 1;
    return (int)syscall(__NR_perf_event_open, &pe, 0, -1, -1, 0);
}

static int collect(struct prec *out, int max, int mode, int withregs)
{
    int fd = perf_open(withregs, 60, PERF_COUNT_SW_CPU_CLOCK);
    size_t data_sz = 4096 * 1024;
    void *base;
    uint64_t head, tail;
    int n = 0;
    if (fd < 0) { printf("[!] perf open errno=%d\n", errno); return 0; }
    base = mmap(NULL, data_sz + 4096, PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0);
    if (base == MAP_FAILED) { printf("[!] mmap errno=%d\n", errno); close(fd); return 0; }
    ioctl(fd, PERF_EVENT_IOC_RESET, 0);
    ioctl(fd, PERF_EVENT_IOC_ENABLE, 0);
    if (mode == 0) {
        for (long i = 0; i < 400000L; i++) syscall(SYS_getppid);
    } else if (mode == 2) {
        struct timespec ts = {0, 1000};
        for (long i = 0; i < 20000L; i++) syscall(SYS_nanosleep, &ts, NULL);
    } else if (mode == 3) {
        for (long i = 0; i < 400000L; i++) syscall(SYS_sched_yield);
    } else if (mode == 4) {
        for (long i = 0; i < 400000L; i++) syscall(SYS_getuid);
    } else if (mode == 5) {
        struct timespec ts = {0, 1000000};  /* 1ms x 1000 = 1s */
        for (long i = 0; i < 1000L; i++) syscall(SYS_nanosleep, &ts, NULL);
    }
    ioctl(fd, PERF_EVENT_IOC_DISABLE, 0);
    {
        struct perf_event_mmap_page *meta = base;
        unsigned char *data = (unsigned char *)base + 4096;
        head = meta->data_head; __sync_synchronize(); tail = meta->data_tail;
        while (tail < head && n < max) {
            struct perf_event_header hdr; size_t off = tail % data_sz;
            memcpy(&hdr, data + off, sizeof(hdr));
            if (hdr.size < sizeof(hdr) || tail + hdr.size > head) { printf("break tail=%llu head=%llu size=%u\n",(unsigned long long)tail,(unsigned long long)head,hdr.size); break; }
            if (hdr.type == PERF_RECORD_SAMPLE) {
                unsigned char *p = data + off + sizeof(hdr);
                memcpy(&out[n].ip, p, 8);
                if (withregs) {
                    uint64_t regs[33]; p += 16; memcpy(regs, p, sizeof(regs));
                    out[n].sp = regs[31]; out[n].x8 = regs[8];
                    out[n].x19 = regs[19]; out[n].x20 = regs[20]; out[n].x25 = regs[25];
                }
                n++;
            }
            tail += hdr.size;
        }
        meta->data_tail = tail;
    }
    munmap(base, data_sz + 4096);
    close(fd);
    return n;
}

static void dump(struct prec *rs, int n, uint64_t text, const char *tag)
{
    uint64_t ips[256]; int ic[256]; int ni = 0;
    printf("=== %s n=%d text=%#llx\n", tag, n, (unsigned long long)text);
    for (int i = 0; i < n; i++) {
        uint64_t off = rs[i].ip - text;
        int k; for (k = 0; k < ni; k++) if (ips[k] == off) break;
        if (k == ni) { if (ni >= 256) continue; ips[ni] = off; ic[ni] = 0; ni++; }
        ic[k]++;
    }
    for (int a = 0; a < ni; a++) for (int b = a + 1; b < ni; b++)
        if (ic[b] > ic[a]) { uint64_t t = ips[a]; int c = ic[a]; ips[a] = ips[b]; ic[a] = ic[b]; ips[b] = t; ic[b] = c; }
    for (int a = 0; a < ni && a < 12; a++) printf("  off=%#llx x%d\n", (unsigned long long)ips[a], ic[a]);
    for (int i = 0; i < n; i++)
        if ((rs[i].ip - text) == 0x151f3a4ULL)
            printf("  [sample at 0x151f3a4] x19=%#llx x20=%#llx x25=%#llx\n",
                   (unsigned long long)rs[i].x19, (unsigned long long)rs[i].x20, (unsigned long long)rs[i].x25);
}

int main(int argc, char **argv)
{
    uint64_t text = strtoull(argv[1], 0, 0);
    int mode = atoi(argv[2]);
    int withregs = atoi(argv[3]);
    struct prec *rs = calloc(400000, sizeof(*rs));
    int n;
    if (argc > 4) { /* exec mode: run a dummy futex pi lock/unlock loop */
        for (long i = 0; i < 200000; i++) syscall(SYS_getppid);
    }
    n = collect(rs, 400000, mode, withregs);
    dump(rs, n, text, "sample");
    return 0;
}
