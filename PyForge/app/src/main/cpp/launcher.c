/* PyForge launcher: the python.org Android package ships libpython but no executable.
 * Built as a PIE and packaged as libpython3.so so Android allows exec() from nativeLibraryDir. */
#include <Python.h>

#include <dlfcn.h>
#include <signal.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>
#include <pthread.h>

extern int __cxa_atexit(void (*)(void *), void *, void *);

/* "Process is running / finished" messages for pip and git, which can stay silent for a long time. */
static void say(const char *text) {
    unsigned long n = 0;
    while (text[n]) n++;
    if (write(1, text, n) < 0) { /* terminal is gone */ }
}

static void *heartbeat(void *unused) {
    (void) unused;
    for (unsigned seconds = 5;; seconds += 5) {
        sleep(5);
        char digits[16], *p = digits + sizeof(digits) - 1;
        unsigned value = seconds;
        *p = 0;
        do { *--p = (char) ('0' + value % 10); value /= 10; } while (value);
        char line[128], *out = line;
        const char *parts[] = {"[PyForge] процесс идёт… ", p, " с\n"};
        for (int i = 0; i < 3; i++) for (const char *c = parts[i]; *c; c++) *out++ = *c;
        *out = 0;
        say(line);
    }
    return 0;
}

static int same(const char *a, const char *b) {
    while (*a && *a == *b) a++, b++;
    return *a == *b;
}

static void finished(void *unused) {
    (void) unused;
    say("[PyForge] процесс завершён. Сейчас нет процессов.\n");
}

/* Terminal commands arrive as: -u -m pip|pfgit ... */
static void watch(int argc, char **argv) {
    if (argc < 4 || !same(argv[2], "-m") || !(same(argv[3], "pip") || same(argv[3], "pfgit"))) return;
    say("[PyForge] процесс идёт…\n");
    __cxa_atexit(finished, 0, 0);
    /* The helper thread takes no signals, so Ctrl+C still reaches Python's main thread. */
    sigset_t all, old;
    sigfillset(&all);
    pthread_sigmask(SIG_BLOCK, &all, &old);
    pthread_t thread;
    pthread_create(&thread, 0, heartbeat, 0);
    pthread_sigmask(SIG_SETMASK, &old, 0);
}

/* Crash report into the terminal: which signal, which library and which instruction. */
static void crash_report(int sig, siginfo_t *info, void *context) {
    char text[512];
    Dl_info where;
    unsigned int word = 0;
    (void) context;
    memset(&where, 0, sizeof(where));
    if (info->si_code > 0) {
        dladdr(info->si_addr, &where);
        if (sig == SIGILL) memcpy(&word, info->si_addr, sizeof(word));
    }
    int n = snprintf(text, sizeof(text),
                     "[PyForge crash] signal %d code %d in %s +0x%lx (%s) insn 0x%08x\n",
                     sig, info->si_code, where.dli_fname ? where.dli_fname : "?",
                     where.dli_fbase ? (unsigned long) ((char *) info->si_addr - (char *) where.dli_fbase) : 0UL,
                     where.dli_sname ? where.dli_sname : "?", word);
    if (n > 0 && write(2, text, strnlen(text, sizeof(text))) < 0) { /* nothing to do */ }
    signal(sig, SIG_DFL);
    if (info->si_code <= 0) raise(sig);
}

static void install_crash_report(void) {
    struct sigaction action;
    memset(&action, 0, sizeof(action));
    action.sa_sigaction = crash_report;
    action.sa_flags = SA_SIGINFO;
    sigaction(SIGILL, &action, NULL);
    sigaction(SIGBUS, &action, NULL);
    sigaction(SIGSEGV, &action, NULL);
}

/* Runs before the constructors of shared libraries, so load-time crashes are reported too. */
__attribute__((section(".preinit_array"), used))
static void (*const preinit_crash_report)(void) = install_crash_report;

int main(int argc, char **argv) {
    watch(argc, argv);
    return Py_BytesMain(argc, argv);
}
