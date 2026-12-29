# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks the scripts mkxp-z loads before a game on Ruby 1.8.7 and 1.9.3 (app/src/main/assets/agvn/mkxp-z/old, with
# mkxp-z's own win32_wrap.rb and mkxp_wrap.rb and the shared agvn_fast.rb, agvn_screen.rb, agvn_scaling.rb,
# agvn_env.rb and agvn_images*.rb), in the order AgvnRgssFiles gives them.
# Run by build-old-ruby.sh with the Android build of each Ruby under qemu; by hand with any Ruby 1.8.7 or 1.9.3:
#   build/agvn-mkxp-z/ruby-host-1.8/miniruby scripts/agvn/mkxp-z/old-ruby/test-old-preload.rb
# Win32API here is mkxp-z's on a phone (MiniFFI): no DLL loads. Graphics, Input and System answer as mkxp-z on a
# 2400x1080 phone with a 544x416 game. Written for Ruby 1.8: no syntax newer than that.
HERE = File.dirname(File.expand_path(__FILE__))
ASSETS = File.expand_path('../../../../app/src/main/assets/agvn/mkxp-z', HERE)
ORDER = %w[old/agvn_old.rb old/agvn_regexp.rb agvn_fast.rb agvn_screen.rb agvn_scaling.rb agvn_env.rb
           mkxp_wrap.rb win32_wrap.rb
           old/agvn_win32.rb old/agvn_win32_screen.rb old/agvn_win32_ini.rb old/agvn_win32_text.rb
           old/agvn_win32_input.rb old/agvn_win32_mouse.rb old/agvn_dl.rb old/agvn_dl_cfunc.rb
           agvn_images.rb agvn_images_tktk.rb agvn_images_trgssx.rb old/agvn_text_files.rb old/agvn_fps.rb]
THIS_RUBY = RUBY_VERSION # agvn_old.rb gives RGSS's number
TMP = File.join(ENV['TMPDIR'] || '/tmp', "agvn-old-preload-#{$$}")
Dir.mkdir(TMP)
at_exit { (Dir.entries(TMP) - %w[. ..]).each { |f| File.delete(File.join(TMP, f)) }; Dir.rmdir(TMP) }
ENV['AGVN_RGSS_FILES_LOG'] = File.join(TMP, 'tim-tep.txt')
ENV['AGVN_RGSS_FPS_FILE'] = File.join(TMP, 'fps.txt')
ENV['AGVN_RGSS_FAST_FILE'] = File.join(TMP, 'fast')
ENV['AGVN_RGSS_SCALING_FILE'] = File.join(TMP, 'scaling')
%w[APPDATA USERNAME COMPUTERNAME].each { |name| ENV.delete(name) } # a phone has none of Windows' variables
$failures = 0
$stdout.sync = true
$KCODE = 'U' if RUBY_VERSION < '1.9' # as mkxp-z sets it

def check(what, got, want = true)
  ok = got == want
  puts "#{ok ? 'ok  ' : 'FAIL'} #{what}#{ok ? '' : ": #{got.inspect}, want #{want.inspect}"}"
  $failures += 1 unless ok
end

def spit(name, bytes)
  path = File.join(TMP, name)
  File.open(path, 'wb') { |f| f.write(bytes) }
  path
end

module Graphics
  class << self
    attr_accessor :frame_count, :drawn, :show_cursor, :box, :smooth_scaling
    def update; @drawn = (@drawn || 0) + 1; @frame_count += 1; end
    def width; 544; end
    def height; 416; end
    def display_width; 1080; end # SDL may give the display upright
    def display_height; 2400; end
    def frame_rate; 60; end
    def resize_screen(width, height); @size = [width, height]; end
    def fixed_aspect_ratio; true; end
    def fixed_aspect_ratio=(_on); @box = @size; end # mkxp-z works out the picture's box again
  end
  self.frame_count = 0
end

module Input
  MOUSELEFT, MOUSERIGHT, MOUSEMIDDLE = 1, 2, 3
  class << self
    attr_accessor :updates, :down
    def update; @updates = (@updates || 0) + 1; end
    def raw_key_states; [false] * 512; end
    def press?(key); key == @down; end
    def mouse_x; 10; end
    def mouse_y; 20; end
  end
end

module System
  def self.is_windows?; false; end
  def self.puts(_line); end
  def self.window_title; 'Game'; end
end

class Win32API # mkxp-z's MiniFFI on a phone
  def initialize(dll, *_args)
    raise "dlopen failed: library \"#{dll}\" not found"
  end

  def call(*_args)
    raise 'MiniFFI call with no function: a native crash on the phone'
  end
  alias_method :Call, :call
end

# Line 115 of the script in the report of 16/12/2026, and one with a "{" at the end of the pattern
BRACES = <<'RUBY'
$agvn_ran = ($agvn_ran || 0) + 1
$agvn_brace = 'fade {1,20,3,4}' =~ /{(\d+),(\d+),(\d+),(\d+)}/ ? [$1, $4] : nil
$agvn_open = 'Item {' =~ /(\w+) {/ ? [$1, __LINE__] : nil
RUBY
PLAIN = "$agvn_plain = 'a11 {b}'[/a1{2} \\{b/]\n"
$RGSS_SCRIPTS = [[1, 'Drago Fade Effect Room', '', BRACES.dup], [2, 'Plain', '', PLAIN.dup]] # as mkxp-z decodes them

ORDER.each do |name| # as mkxp-z does: the file's text, evaluated under its name
  src = File.open(File.join(ASSETS, name), 'rb') { |f| f.read }
  src.force_encoding('UTF-8') if src.respond_to?(:force_encoding)
  eval(src, TOPLEVEL_BINDING, name)
end
check 'every script loaded', defined?(AgvnText) && defined?(DL::CFunc) && Graphics.respond_to?(:agvn_fps_update)
check 'RUBY_VERSION is that of the engine\'s own Ruby', RUBY_VERSION, defined?(Encoding) ? '1.9.2' : '1.8.1'
check 'the app gave no Windows drive: no folder is made up', ENV['APPDATA'], nil # test-agvn-env.rb has the rest
check 'the names need no drive', [ENV['USERNAME'], ENV['COMPUTERNAME']], %w[xuser LOCALHOST]

# --- a "{" that repeats nothing in a regular expression --------------------------------------------------------------
check 'no script ran while Ruby looked at it', $agvn_ran, nil
$RGSS_SCRIPTS.each { |script| eval(script[3], TOPLEVEL_BINDING, script[1]) } # 1.8.7 alone stops here, SyntaxError
check 'a "{" that begins a pattern is the character', $agvn_brace, %w[1 4]
check 'and one that ends it, on the same line', $agvn_open, ['Item', 3]
check 'a script without one is as it was', [$RGSS_SCRIPTS[1][3], $agvn_plain], [PLAIN, 'a11 {b']
check 'a pattern made in the game too', 'x{12,3}'[Regexp.new('{(\d+),(\d+)}|{y'), 2], '3'
check 'and with Regexp.compile\'s options', Regexp.compile('^{A', Regexp::IGNORECASE) =~ '{a', 0
check 'a wrong pattern is still an error', (Regexp.new('(a') rescue $!.class), RegexpError
unless defined?(Encoding)
  log = File.open(ENV['AGVN_RGSS_FILES_LOG'], 'rb') { |f| f.read }
  check 'tim-tep.txt names the script and its lines', log.include?("script 0 'Drago Fade Effect Room', dòng 2, 3)")
end

# --- Win32API under any spelling, and none stopping the game ---------------------------------------------------------
find = Win32API.new('user32', 'FindWindow', 'pp', 'i')
check 'FindWindow finds FindWindowA: the game window', find.call('RGSS Player', 0), 42
upper = Win32API.new('USER32.DLL', 'findwindowa', 'pp', 'i')
check 'USER32.DLL is user32, and Call is call', upper.Call('rgss player', 0), 42
check 'another program has no window', find.call('Notepad', 0), 0
light = (Win32API.new('System/KGL2.klib', 'Init', '', 'i') rescue $!)
check 'a DLL no constant can be named after', light.class, Win32API
check 'its function returns 0', (light.call rescue $!), 0
check 'a frozen Win32API calls too', (Win32API.new('nope.dll', 'F', '', 'i').freeze.call(1) rescue $!), 0
check 'a function said to return a string returns one',
      %w[P p].map { |ex| Win32API.new('RGSS102E.dll', 'RGSSGetPathWithRTP', 'L', ex).call(1) }, ['', '']
log = File.open(ENV['AGVN_RGSS_FILES_LOG'], 'rb') { |f| f.read }
check 'tim-tep.txt names it once', log.scan('System/KGL2.klib!Init').size, 1

# --- the screen, as a full-screen script measures it -----------------------------------------------------------------
metrics = Win32API.new('user32.dll', 'GetSystemMetrics', 'i', 'i')
check 'the screen is the phone, turned as the game', [metrics.call(0), metrics.call(1)], [2400, 1080]
rect = [9, 9, 9, 9].pack('l4')
check 'GetClientRect succeeds', Win32API.new('user32', 'GetClientRect', 'lp', 'i').call(42, rect), 1
check 'and gives the game size', rect.unpack('l4'), [0, 0, 544, 416]
ratio = [metrics.call(0) / rect.unpack('l4')[2].to_f, metrics.call(1) / rect.unpack('l4')[3].to_f].min
check 'so a ratio is a number', ratio.nan? ? 'NaN' : ratio.to_i, 2
Graphics.resize_screen(1280, 704)
check 'the picture has the box of the size a game sets', Graphics.box, [1280, 704]

# --- .ini files ------------------------------------------------------------------------------------------------------
ini = "[Game]\r\nTitle=\"Hoa\"\r\n; note\r\n[Screen]\r\nRatio = 2x\r\n"
ini = spit('Game.ini', [0xEF, 0xBB, 0xBF].pack('C3') + ini) # as Windows' Notepad saves UTF-8
gpps = Win32API.new('kernel32', 'GetPrivateProfileString', 'pppplp', 'l')
buf = "\0" * 16
check 'a key is read', [gpps.call('game', 'TITLE', 'none', buf, 16, ini), buf[0, 4]], [3, "Hoa\0"]
buf = "\0" * 16
check 'a missing key gives the default', [gpps.call('Game', 'Nope', 'dflt', buf, 16, ini), buf[0, 5]], [4, "dflt\0"]
gppi = Win32API.new('kernel32', 'GetPrivateProfileInt', 'ppip', 'i')
check 'a number, and the default for none', [gppi.call('Screen', 'Ratio', 7, ini), gppi.call('Screen', 'No', 7, ini)],
      [2, 7]

# --- text between code pages -----------------------------------------------------------------------------------------
m2w = Win32API.new('kernel32', 'MultiByteToWideChar', 'ilpipi', 'i')
w2m = Win32API.new('kernel32', 'WideCharToMultiByte', 'ilpipipp', 'i')
wide = "\0" * 16
utf8 = [0x61, 0xC3, 0xA9, 0].pack('C*') # "a", e with an acute accent, and the 0 that ends it
# Ruby 1.9 built without its encodings (the build computer's miniruby) converts nothing: the stand-ins return 0
if defined?(Encoding) && !('a'.encode('UTF-16LE') rescue nil)
  check 'no encodings in this Ruby: no conversion, and no error', m2w.call(65001, 0, utf8, -1, wide, 8), 0
else
  check 'UTF-8 to UTF-16', [m2w.call(65001, 0, utf8, -1, wide, 8), wide[0, 6].unpack('v3')], [3, [0x61, 0xE9, 0]]
  check 'the room needed, when none is given', m2w.call(65001, 0, utf8, -1, nil, 0), 3
  back = "\0" * 8
  check 'UTF-16 to UTF-8', [w2m.call(65001, 0, wide, 2, back, 8, nil, nil), back[0, 3].unpack('C3')],
        [3, [0x61, 0xC3, 0xA9]]
end
sjis = [0x82, 0xA0].pack('C2') # hiragana a, as a Japanese PC writes it
if !defined?(Encoding)
  check 'Ruby 1.8 has no code pages: 0, as with no stand-in', m2w.call(0, 0, sjis, 2, wide, 8), 0
elsif ('a'.encode('Windows-31J') rescue nil)
  check 'the PC\'s own code page is Japanese', [m2w.call(0, 0, sjis, 2, wide, 8), wide[0, 2].unpack('v')], [1, [0x3042]]
end

# --- keys and the mouse ----------------------------------------------------------------------------------------------
state = Win32API.new('user32', 'GetAsyncKeyState', 'i', 'i')
Input.updates = 0
3.times { Graphics.update } # a game with its own input never runs mkxp-z's Input.update
Input.down = Input::MOUSELEFT
check 'a mouse button is read with mkxp-z\'s own press?', state.call(1) != 0, true
check 'after mkxp-z\'s update, run once for the frame', [state.call(0x41), Input.updates], [0, 1]
cursor = Win32API.new('user32', 'ShowCursor', 'i', 'i')
turns = 0
turns += 1 while cursor.call(0) >= 0 && turns < 10
check 'hiding the cursor in a loop ends', [turns, Graphics.show_cursor], [0, false]

# --- DL --------------------------------------------------------------------------------------------------------------
ptr = DL::CPtr.new(DL.malloc(256), 256)
check 'a DL buffer reaches a stand-in by its address',
      [Win32API.new('user32', 'GetKeyboardState', 'i', 'i').call(ptr.to_i) ? 1 : 0, ptr[0x41], ptr.size], [1, 0, 256]
ptr[3] = 200
check 'a byte reads as C\'s char', ptr[3], -56
func = DL::CFunc.new(DL.dlopen('user32')['GetSystemMetrics'], DL::TYPE_LONG)
check 'a function called through DL is the stand-in', func.call([0]), 2400
check 'a C string through DL', find.call(DL::CPtr['RGSS Player'].to_i, 0), 42

# --- text files ------------------------------------------------------------------------------------------------------
crlf = spit('text.txt', "a\r\nb\r\n")
want = defined?(Encoding) ? "a\nb\n" : "a\r\nb\r\n" # Ruby 1.8 has no text mode
check 'a text file reads as on Windows', File.open(crlf) { |f| f.read }, want
check 'with open and "r" too', open(crlf, 'r') { |f| f.gets }, want[0, want.index('b')]
check 'and with File.read and readlines', [File.read(crlf), File.readlines(crlf).size], [want, 2]
check 'a binary file keeps its bytes', File.open(crlf, 'rb') { |f| f.read }, "a\r\nb\r\n"
check 'writing is not touched', File.open(spit('out.txt', ''), 'w') { |f| f.write("x\r\n") }, 3

# --- frames per second, and fast-forward -----------------------------------------------------------------------------
clock = 100.0
(class << AgvnOld; self; end).send(:define_method, :now) { clock += 0.5 } # half a second for each frame
Graphics.instance_variable_set(:@agvn_fps_since, nil) # the frames above ran on the real clock
Graphics.instance_variable_set(:@agvn_fps_frames, 0)
6.times { Graphics.update } # the fifth is 2 s after the first
check 'the frame rate goes to the HUD\'s file', File.open(ENV['AGVN_RGSS_FPS_FILE'], 'rb') { |f| f.read }, '2.5 60'
spit('fast', 'xxx') # as many bytes as the speed
AgvnFast.instance_variable_set(:@looked, AgvnFast::EVERY) # the flag file is looked at on the next frame
drawn, counted = Graphics.drawn, Graphics.frame_count
30.times { Graphics.update }
check 'fast-forward draws one frame in three, and counts each',
      [Graphics.drawn - drawn, Graphics.frame_count - counted], [10, 30]
spit('scaling', "\0" * 4) # one byte more than the number of the way to enlarge the picture
AgvnScaling::EVERY.times { Graphics.update }
check 'the way picked to enlarge the picture shows', Graphics.smooth_scaling, 3

puts($failures == 0 ? "test-old-preload: ok on Ruby #{THIS_RUBY}" : "test-old-preload: #{$failures} failed")
exit($failures == 0 ? 0 : 1)
