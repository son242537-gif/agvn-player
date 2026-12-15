/* AGVN Player (agvn.io) - MIT License (see LICENSE). */
/* For run-test.sh, under libagvnfastdir.so: threads look files up in the game's folder while a timer's signal
 * handler does the same in whatever thread it lands on, and the main thread forks again and again; every child
 * looks a file up too. Nothing may wait for good: run-test.sh gives it a few seconds. Usage: never-waits ROOT. */
#define _GNU_SOURCE
#include <fcntl.h>
#include <pthread.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <sys/stat.h>
#include <sys/time.h>
#include <sys/wait.h>
#include <unistd.h>

static char missing[4096], there[4096], dir[4096];
static volatile int stop;

static void look(void) {
  struct stat st;
  stat(missing, &st);
  stat(there, &st);
  int fd = open(dir, O_DIRECTORY);
  if (fd >= 0) close(fd);
}

static void on_timer(int sig) {
  (void)sig;
  look();
}

static void *worker(void *arg) {
  (void)arg;
  while (!stop) look();
  return NULL;
}

int main(int argc, char **argv) {
  if (argc < 2) return 2;
  snprintf(dir, sizeof dir, "%s/prefix/dosdevices/d:/G/Managed", argv[1]);
  snprintf(missing, sizeof missing, "%s/UnityEditor.CoreModule.dll", dir);
  snprintf(there, sizeof there, "%s/mscorlib.dll", dir);
  signal(SIGALRM, on_timer);
  struct itimerval every = {{0, 300}, {0, 300}};
  setitimer(ITIMER_REAL, &every, NULL);
  pthread_t t[6];
  for (int i = 0; i < 6; i++) pthread_create(&t[i], NULL, worker, NULL);
  int bad = 0;
  for (int i = 0; i < 400; i++) {
    pid_t pid = fork();
    if (pid == 0) {
      struct stat st;
      look();
      _exit(stat(there, &st) == 0 && stat(missing, &st) != 0 ? 0 : 1);
    }
    int status = 0;
    while (waitpid(pid, &status, 0) < 0) {}
    if (!WIFEXITED(status) || WEXITSTATUS(status)) bad++;
  }
  stop = 1;
  for (int i = 0; i < 6; i++) pthread_join(t[i], NULL);
  printf("never waits: 400 forks beside 6 threads and a signal every 0.3 ms, %d children wrong\n", bad);
  return bad != 0;
}
