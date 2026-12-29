# AGVN Player (agvn.io) - MIT License (see LICENSE).
# What test-agvn-images.rb has in the place of mkxp-z. Win32API is mkxp-z's on a phone: no DLL loads. Bitmap keeps its
# pixels as mkxp-z's raw_data gives them (red, green, blue, alpha) and notes what was asked of the graphics chip. Written
# for Ruby 1.8: no syntax newer than that.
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
