/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* Test game for agvn/AgvnClientQueue: after a click it reads no event for 20 seconds (or as many as its argument
   says), as a game that loads in its window's thread does. Then it shows what reached it, and writes that to
   sleeper.log when it closes. 3 seconds after it has read all of it, the next click makes it sleep again. Let it sleep
   three times: drag over it and tap it meanwhile, and keep a finger moving as it wakes. Pass: the app's own bar and
   menu work all the while, "presses" and "releases" are the taps made, and "last" is where the finger was last.
   Build: x86_64-w64-mingw32-gcc -O2 -mwindows -o sleeper.exe sleeper.c -lgdi32 */
#include <windows.h>
#include <stdio.h>
#include <stdlib.h>
static int seconds = 20, ready = 1, sleeps, moves, presses, releases, x, y;
static void result(char *text) {
  sprintf(text, "sleep %d\nmoves %d\npresses %d\nreleases %d\nlast %d,%d\n", sleeps, moves, presses, releases, x, y);
}
static LRESULT CALLBACK proc(HWND h, UINT m, WPARAM w, LPARAM l) {
  char text[200];
  if (m == WM_MOUSEMOVE || m == WM_LBUTTONDOWN || m == WM_LBUTTONUP) {
    x = (short)LOWORD(l); y = (short)HIWORD(l);
    if (m == WM_MOUSEMOVE) moves++; else if (m == WM_LBUTTONDOWN) presses++; else releases++;
    if (m == WM_LBUTTONUP && ready) { /* a click is over */
      HDC dc = GetDC(h);
      sprintf(text, "Asleep for %d seconds: drag here, tap here, use the app's menu.", seconds);
      TextOutA(dc, 20, 160, text, lstrlenA(text));
      ReleaseDC(h, dc); GdiFlush();
      Sleep(seconds * 1000);
      ready = 0; sleeps++; moves = presses = releases = 0;
      SetTimer(h, 1, 3000, NULL); /* Windows sends it only when no input is waiting */
    }
    InvalidateRect(h, NULL, TRUE);
  } else if (m == WM_TIMER) {
    KillTimer(h, 1); ready = 1;
    InvalidateRect(h, NULL, TRUE);
  } else if (m == WM_PAINT) {
    PAINTSTRUCT ps; RECT r = {20, 20, 620, 460}; HDC dc = BeginPaint(h, &ps);
    if (sleeps) result(text); else text[0] = 0;
    if (ready) lstrcatA(text, "Tap here: the window then sleeps.");
    DrawTextA(dc, text, -1, &r, DT_LEFT);
    EndPaint(h, &ps);
    return 0;
  } else if (m == WM_DESTROY) {
    FILE *out = fopen("sleeper.log", "w");
    result(text);
    if (out) { fputs(text, out); fclose(out); }
    PostQuitMessage(0);
  }
  return DefWindowProcW(h, m, w, l);
}
int WINAPI WinMain(HINSTANCE inst, HINSTANCE p, LPSTR c, int n) {
  if (atoi(c) > 0) seconds = atoi(c);
  WNDCLASSW wc = {0}; wc.lpfnWndProc = proc; wc.hInstance = inst; wc.lpszClassName = L"sleeper";
  wc.hCursor = LoadCursor(NULL, IDC_ARROW); wc.hbrBackground = (HBRUSH)(COLOR_WINDOW + 1);
  RegisterClassW(&wc);
  HWND hwnd = CreateWindowW(L"sleeper", L"sleeper", WS_OVERLAPPEDWINDOW, 0, 0, 640, 480, NULL, NULL, inst, NULL);
  ShowWindow(hwnd, n);
  MSG msg;
  while (GetMessageW(&msg, NULL, 0, 0) > 0) { TranslateMessage(&msg); DispatchMessageW(&msg); }
  return 0;
}
