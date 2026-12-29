# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks app/src/main/assets/agvn/mkxp-z/agvn_images.rb, agvn_images_tktk.rb and agvn_images_trgssx.rb (the picture DLLs
# scripts carry: tktk_bitmap, bado_bmp, TRGSSX) on a PC, with any Ruby:
#   ruby scripts/agvn/mkxp-z/test-agvn-images.rb
# Win32API is mkxp-z's on a phone: no DLL loads. Bitmap keeps its pixels as mkxp-z's raw_data gives them (red, green,
# blue, alpha) and notes what was asked of the graphics chip. Written for Ruby 1.8: no syntax newer than that.
ASSETS = File.expand_path('../../../app/src/main/assets/agvn/mkxp-z', File.dirname(File.expand_path(__FILE__)))
LOG = File.join(ENV['TMPDIR'] || '/tmp', "agvn-images-#{$$}.txt")
ENV['AGVN_RGSS_FILES_LOG'] = LOG
OLD = RUBY_VERSION < '2'
$failures = 0
$KCODE = 'U' if RUBY_VERSION < '1.9'

def check(what, got, want)
  puts "#{got == want ? 'ok  ' : 'FAIL'} #{what}#{got == want ? '' : ": #{got.inspect}, want #{want.inspect}"}"
  $failures += 1 unless got == want
end

[:Graphics, :Bitmap, :Rect, :Input, :Win32API].each { |c| Object.send(:remove_const, c) if Object.const_defined?(c) }

module Graphics
  class << self
    attr_accessor :frame_count
    def update; end
    def width; 544; end
    def height; 416; end
  end
  self.frame_count = 0
end

module Input
  MOUSELEFT, MOUSERIGHT, MOUSEMIDDLE = 1, 2, 3
end

module System
  def self.is_windows?; false; end
  def self.puts(_line); end
end

class Win32API
  def initialize(dll, *_args)
    raise "dlopen failed: library \"#{dll}\" not found"
  end

  def call(*_args); end
end

Rect = Struct.new(:x, :y, :width, :height)

class Bitmap
  attr_reader :width, :height, :asked
  attr_accessor :raw_data

  def initialize(width, height, pixel = 0)
    @width, @height, @asked = width, height, []
    @raw_data = [pixel].pack('V') * (width * height)
  end

  def rect; Rect.new(0, 0, @width, @height); end
  def disposed?; @disposed ? true : false; end
  def dispose; @disposed = true; end
  def blur; @asked << :blur; end
  def clear; @asked << :clear; end
  def to_file(path); @asked << path; end
  def stretch_blt(to, _src, from, opacity = 255); @asked << [to.to_a, from.to_a, opacity]; end

  def blt(x, y, src, from, opacity = 255) # whole pixels only, enough for shapes
    @asked << [x, y, from.to_a, opacity]
    to, of = all, src.all
    from.height.times do |j|
      from.width.times do |i|
        p = of[(from.y + j) * src.width + from.x + i]
        next if p >> 24 == 0 || x + i < 0 || y + j < 0 || x + i >= @width || y + j >= @height
        to[(y + j) * @width + x + i] = p
      end
    end
    @raw_data = to.pack('V*')
  end

  def all; @raw_data.unpack('V*'); end
  def [](x, y); all[y * @width + x]; end
  def rows; (0...@height).map { |y| all[y * @width, @width].map { |p| p == 0 ? '.' : '#' }.join }; end
end

(OLD ? %w[old/agvn_old.rb win32_wrap.rb old/agvn_win32.rb] : %w[win32_wrap.rb agvn_win32.rb]).each do |name|
  load File.join(ASSETS, name)
end
%w[agvn_images.rb agvn_images_tktk.rb agvn_images_trgssx.rb].each { |name| load File.join(ASSETS, name) }

def tktk(name, *args)
  Win32API.new('System/tktk_bitmap', name, 'l' * args.size, 'l').call(*args)
end

def trgssx(name, *args)
  Win32API.new('TRGSSX.dll', name, 'l' * args.size, 'l').call(*args)
end

def info(bmp) # as the KGC script hands a bitmap over
  [bmp.object_id, bmp.width, bmp.height].pack('l!3')
end

RED = 0xff0000ff
GREY = 0xff646464

# --- tktk_bitmap ------------------------------------------------------------------------------------------------------
pic = Bitmap.new(4, 2, RED)
mask = Bitmap.new(2, 2, 0xff000000)
mask.raw_data = [0xff000000, 0x80000000, 0, 0xff000000].pack('V*')
check 'ClipMask succeeds', tktk('ClipMask', pic.object_id, mask.object_id, 1, 0, 0), 0
check 'the mask gives the picture its alpha, none outside', pic.all, [0xff, RED, 0x800000ff, 0xff, 0xff, 0xff, RED, 0xff]
pic = Bitmap.new(4, 2, RED)
tktk('ClipMask', pic.object_id, mask.object_id, 3, 1, 1)
check 'or leaves what is outside', pic.all, [RED] * 8
tktk('ClipMask', pic.object_id, mask.object_id, 2, 0, 1)
check 'on a mask that hangs over', pic.all, [RED, RED, RED, 0x800000ff, RED, RED, 0xff, RED]
check 'a bitmap that is gone', tktk('ClipMask', pic.object_id, 7, 0, 0, 0), -1
gone = Bitmap.new(1, 1)
gone.dispose
check 'or disposed of', tktk('InvertColor', gone.object_id), -1

pic = Bitmap.new(2, 1, 0x80102030)
tktk('InvertColor', pic.object_id)
check 'InvertColor keeps alpha', pic.all, [0x80efdfcf] * 2
pic = Bitmap.new(1, 1, 0x80102030)
tktk('ChangeTone', pic.object_id, 16, -255, 255)
check 'ChangeTone, red first, within 0 to 255', pic.all, [0x80ff0040]
pic = Bitmap.new(8, 8, RED)
tktk('Blur', pic.object_id, 3)
check 'Blur is the engine\'s', pic.asked, [:blur] * 6
pic = Bitmap.new(5, 2, 0)
pic.raw_data = [0xff000000, 0xff000064, 0xff0000c8, 0, 7, 0xff000064, 0xff0000c8, 0xff000000, 0, 9].pack('V*')
tktk('Mosaic', pic.object_id, 0, 0, 4, 2, 2, 2)
check 'Mosaic, the mean of each block, alpha counted', pic.all,
      [0xff000064, 0xff000064, 0x7f000064, 0x7f000064, 7, 0xff000064, 0xff000064, 0x7f000064, 0x7f000064, 9]

spot = Bitmap.new(1, 1, 0xff321e0a)
[[1, 0xff96826e], [2, 0xff32465a], [3, 0xff130b03], [4, 0xff7c7168]].each do |mode, want|
  pic = Bitmap.new(2, 1, GREY)
  tktk('BlendBlt', pic.object_id, 1, 0, spot.object_id, 0, 0, 1, 1, mode, 255)
  check "BlendBlt mode #{mode}", pic.all, [GREY, want]
end
pic = Bitmap.new(2, 2, GREY)
tktk('BlendBlt', pic.object_id, 1, 1, spot.object_id, 0, 0, 1, 1, 0, 300)
check 'and over: the engine\'s blt', pic.asked, [[1, 1, [0, 0, 1, 1], 255]]

pic = Bitmap.new(1, 2)
pic.raw_data = "\1\2\3\4\5\6\7\10"
buf = '....' * 3
tktk('GetPixelData', pic.object_id, buf, 0)
check 'GetPixelData: from the bottom up, blue first', buf, "\7\6\5\10\3\2\1\4...."
check 'a buffer too small is not touched', [tktk('GetPixelData', pic.object_id, 'x', 0)], [-1]
back = Bitmap.new(1, 2)
tktk('SetPixelData', back.object_id, buf, 0)
check 'SetPixelData puts them back', back.all, pic.all
tktk('PngSaveA', 'Save\\1.png', pic.object_id, 9, 0)
check 'PngSaveA', pic.asked, ['Save/1.png']

# --- bado_bmp ---------------------------------------------------------------------------------------------------------
to = Bitmap.new(4, 4, RED)
check 'bilinear', Win32API.new('System/bado_bmp.dll', 'bilinear', 'l8', 'l').call(to.object_id, pic.object_id, 4, 4, 0, 0, 1, 2), 1
check 'clears, then stretches', to.asked, [:clear, [[0, 0, 4, 4], [0, 0, 1, 2], 255]]
turned = Bitmap.new(2, 2, RED)
from = Bitmap.new(2, 2)
from.raw_data = [1, 2, 3, 4].pack('V*')
turn = Win32API.new('System/bado_bmp', 'rotate', 'l11', 'l')
turn.call(turned.object_id, from.object_id, 2, 2, 0, 0, 2, 2, 90, 1000, 1000)
check 'rotate, a quarter against the clock', turned.all, [2, 4, 1, 3]
small = Bitmap.new(2, 2, RED)
turn.call(small.object_id, from.object_id, 2, 2, 0, 0, 1, 1, 0, 1000, 1000)
check 'nothing around the picture', small.all, [1, 0, 0, 0]

# --- TRGSSX -----------------------------------------------------------------------------------------------------------
check 'its version', trgssx('DllGetVersion'), 110
trgssx('SetSmoothingMode', 2)
check 'a setting is kept', [trgssx('GetSmoothingMode'), trgssx('GetInterpolationMode')], [2, 0]
pic = Bitmap.new(2, 1, 0x80ffff00)
trgssx('RopBlt', info(pic), 0, 0, 1, 1, info(Bitmap.new(1, 1, 0xff0ff0ff)), 0, 0, 0x8800c6)
check 'RopBlt with SRCAND keeps alpha', pic.all, [0x800ff000, 0x80ffff00]
pic = Bitmap.new(9, 9)
trgssx('StretchBltR', info(pic), 1, 2, 3, 4, info(spot), 0, 0, 1, 1, 128)
check 'StretchBltR', pic.asked, [[[1, 2, 3, 4], [0, 0, 1, 1], 128]]
pic = Bitmap.new(8, 4)
trgssx('SkewBltR', info(pic), 0, 0, info(Bitmap.new(2, 4, RED)), 0, 0, 2, 4, 45, 255)
check 'SkewBltR leans to the right', pic.rows, ['....##..', '...##...', '..##....', '.##.....']
square = [1, 1, 5, 1, 5, 4, 1, 4].pack('l!8')
pic = Bitmap.new(7, 6)
trgssx('FillPolygon', info(pic), square, 4, 0xffff0000, 0xffff0000)
check 'FillPolygon', pic.rows, ['.......', '.####..', '.####..', '.####..', '.......', '.......']
check 'its colour is alpha, red, green, blue', pic[2, 2], RED
pic = Bitmap.new(7, 6)
trgssx('FillPolygon', info(pic), square, 4, -1, 0xff000000)
check 'from the middle out', pic[3, 2] & 255 > pic[1, 1] & 255, true
pic = Bitmap.new(8, 7)
trgssx('DrawPolygon', info(pic), [2, 2, 6, 2, 6, 5, 2, 5].pack('l!8'), 4, 0xffff0000, 2)
check 'DrawPolygon leaves the middle', [pic[3, 3] >> 24, pic[3, 1] >> 24, pic[3, 5] >> 24], [0, 255, 255]
pic = Bitmap.new(21, 21)
trgssx('FillRegularPolygon', info(pic), 10, 10, 8, 3, 0xffff0000, 0xffff0000)
wide = pic.rows.map { |r| r.count('#') }.select { |n| n > 0 }
check 'a triangle stands on its side', [wide, wide[0] < 3, wide[-1] > 11], [wide.sort, true, true]
check 'a shape off the picture', trgssx('FillRegularPolygon', info(pic), -50, 10, 8, 3, 1, 1), 0
pic = Bitmap.new(21, 21)
trgssx('DrawSpoke', info(pic), 10, 10, 8, 4, 0xffff0000, 2)
check 'DrawSpoke crosses in the middle', [pic[10, 4] == RED, pic[4, 10] == RED, pic[4, 4]], [true, true, 0]
check 'text is not here', trgssx('DrawTextNaA', info(pic)), 0

# --- a script that asks at every frame --------------------------------------------------------------------------------
class Slow
  def self.run(frames)
    frames.times do
      AgvnImages.run(:Tktk_bitmap, :Test, -1) { sleep 0.55; 1 }
      Graphics.frame_count += 2
    end
  end
end
AgvnImages.run(:Tktk_bitmap, :Load, -1) { sleep 2.2; 1 }
check 'one long job is no reason to stop', AgvnImages.run(:Tktk_bitmap, :Load, -1) { 1 }, 1
Slow.run(5)
check 'half of the time at every frame is', AgvnImages.run(:Tktk_bitmap, :Test, -1) { 1 }, 0
log = File.open(LOG, 'rb') { |f| f.read }
check 'and tim-tep.txt says so', log.include?('Tktk_bitmap!Test (RuntimeError: too slow'), true

# --- a script with a way of its own for a missing TRGSSX (Ruby 3.1 only) ----------------------------------------------
unless OLD
  load File.join(ASSETS, 'agvn_win32_rescue.rb')
  dir = File.join(ENV['TMPDIR'] || '/tmp', "agvn-images-#{$$}")
  Dir.mkdir(dir)
  Dir.chdir(dir) do
    File.write('TRGSSX.dll', 'MZ')
    File.write('kgc.rb', "$own = begin\n  Win32API.new('TRGSSX.dll', 'DllGetVersion', 'v', 'l').call\nrescue\n  :own\nend\n")
    load File.join(dir, 'kgc.rb')
    check 'keeps it', $own, :own
    %w[TRGSSX.dll kgc.rb].each { |f| File.delete(f) }
  end
  Dir.rmdir(dir)
end
File.delete(LOG)
exit($failures == 0 ? 0 : 1)
