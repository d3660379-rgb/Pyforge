/* Minimal bionic start-up (the role of the NDK's crtbegin_dynamic.o) plus the PyForge launcher. */
typedef struct { void (**preinit_array)(void); void (**init_array)(void); void (**fini_array)(void); } structors_t;
extern _Noreturn void __libc_init(void *raw_args, void (*onexit)(void),
                                  int (*slingshot)(int, char **, char **), const structors_t *structors);
extern int Py_BytesMain(int argc, char **argv);

typedef long pthread_t;
typedef struct { unsigned long bits; } sigset_t;
#define SIG_BLOCK 0
#define SIG_SETMASK 2
extern long write(int, const void *, unsigned long);
extern unsigned sleep(unsigned);
extern int pthread_create(pthread_t *, const void *, void *(*)(void *), void *);
extern int pthread_sigmask(int, const sigset_t *, sigset_t *);
extern int __cxa_atexit(void (*)(void *), void *, void *);
static int sigfillset(sigset_t *set) { set->bits = ~0UL; return 0; }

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

static int launcher_main(int argc, char **argv, char **envp) { (void) envp; watch(argc, argv); return Py_BytesMain(argc, argv); }

__attribute__((used)) static void start_c(void *raw_args) {
    static const structors_t none;
    __libc_init(raw_args, 0, launcher_main, &none);
}

__asm__(".text\n.global _start\n.type _start,%function\n_start:\n"
        " hint #34\n mov x29, #0\n mov x30, #0\n mov x0, sp\n b start_c\n");

/* Android API level 26 ident note. */
__attribute__((section(".note.android.ident"), used, aligned(4)))
static const struct { int namesz, descsz, type; char name[8]; int api; } note = {8, 4, 1, "Android", 26};
