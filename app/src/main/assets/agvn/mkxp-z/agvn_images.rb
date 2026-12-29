# Copyright (c) 2026 agvn.io. GPL-2.0-or-later (see below). Loaded by mkxp-z after the Win32API stand-ins of either
# Ruby (agvn_win32.rb, old/agvn_win32.rb), before the game's scripts. Written in the Ruby 1.8.7, 1.9.3 and 3.1 all read.
# DLLs many RPG Maker scripts carry to work on a picture: tktk_bitmap and bado_bmp (agvn_images_tktk.rb),
# TRGSSX (agvn_images_trgssx.rb). A phone cannot load them and their functions returned 0: a picture stayed as it was,
# unmasked, unblurred (Rei and the Floating City asked for tktk_bitmap!ClipMask, 08/11/2026).
# What the functions take and what they make of a pixel follows the stand-ins of mkxp-z for the PS Vita
# (https://github.com/Asukate/mkxp-z-vita by Asukate and the authors of mkxp-z, binding/bitmap-dll.cpp and
# src/util/bitmap-dll-ops.h as of 16/12/2026, GPL-2.0-or-later); written anew here. Work the engine can do on the
# graphics chip goes there (blt, stretch_blt, blur); the rest is counted in Ruby, 0.04-0.6 s for 640x480 on a PC, more
# on a phone. That is nothing for a picture made once; a script that asks at every frame would crawl, so a function
# that eats half the game's time does nothing from then on, as before there was a stand-in.
module AgvnImages
  class NoBitmap < StandardError
  end
  WINDOW = 4.0 # seconds in which a function's time is weighed
  @spent = {}
  @off = {}

  class << self
    # The function {name} of {dll}: {work} gets its arguments; {failed} is what it returns for no such bitmap
    def stand_in(dll, name, failed = -1, &work)
      Win32API_Impl.const_set(dll, Module.new) unless Win32API_Impl.const_defined?(dll)
      Win32API_Impl.const_get(dll).const_set(name, Class.new do
        define_method(:call) { |args| AgvnImages.run(dll, name, failed) { work.call(*args) } }
      end)
    end

    def run(dll, name, failed)
      key = "#{dll}!#{name}"
      return 0 if @off[key]
      from = Time.now.to_f
      result = begin
        yield
      rescue NoBitmap
        failed
      end
      weigh(key, from, Time.now.to_f, dll, name)
      result.is_a?(Integer) ? result : 0
    end

    # Off once it takes half of the time while the game goes on drawing; loading many pictures at once is not that
    def weigh(key, from, now, dll, name)
      seen = @spent[key]
      seen = @spent[key] = [from, 0.0, Graphics.frame_count] if seen.nil? || from - seen[0] > WINDOW
      seen[1] += now - from
      return if seen[1] < WINDOW / 2 || Graphics.frame_count - seen[2] < 5
      @off[key] = true
      AgvnWin32.stood_in(dll, name, RuntimeError.new('too slow at every frame, left alone'))
    end

    # The bitmap a script names by its object_id, or by [object_id, width, height] in C's longs (TRGSSX)
    def bitmap(arg)
      arg = arg.unpack(arg.bytesize >= 24 ? 'q' : 'l')[0] if arg.is_a?(String)
      found = begin
        ObjectSpace._id2ref(arg)
      rescue StandardError
        nil
      end
      raise NoBitmap unless found.is_a?(Bitmap) && !found.disposed?
      found
    end

    # Pixels as numbers: 0xAABBGGRR
    def pixels(bmp)
      bmp.raw_data.unpack('V*')
    end

    def paint(bmp, pixels)
      bmp.raw_data = pixels.pack('V*')
      0
    end

    def limit(v, most = 255)
      v < 0 ? 0 : (v > most ? most : v)
    end

    # Every pixel of {dst} from {dx}, {dy} becomes what the block makes of it and of {src}'s pixel for it
    def each_pair(dst, dx, dy, src, sx, sy, w, h)
      left = [0, -dx, -sx].max
      top = [0, -dy, -sy].max
      right = [w, dst.width - dx, src.width - sx].min
      bottom = [h, dst.height - dy, src.height - sy].min
      return 0 if left >= right || top >= bottom
      to = pixels(dst)
      from = pixels(src)
      (top...bottom).each do |y|
        i = (dy + y) * dst.width + dx + left
        j = (sy + y) * src.width + sx + left
        (right - left).times do |x|
          to[i + x] = yield(to[i + x], from[j + x])
        end
      end
      paint(dst, to)
    end

    # Modes: 0 over, 1 add, 2 take away, 3 multiply, 4 lighten (dodge)
    def blend(dst, dx, dy, src, sx, sy, w, h, mode, opacity)
      opacity = limit(opacity)
      return -1 if dst.equal?(src)
      unless (1..4).include?(mode)
        dst.blt(dx, dy, src, Rect.new(sx, sy, w, h), opacity)
        return 0
      end
      each_pair(dst, dx, dy, src, sx, sy, w, h) do |d, s|
        a = (s >> 24) * opacity / 255
        next d if a == 0
        out = [d >> 24, a].max << 24
        [0, 8, 16].each do |shift|
          c = (d >> shift) & 255
          b = (s >> shift) & 255
          made = case mode
                 when 1 then c + b > 255 ? 255 : c + b
                 when 2 then c < b ? 0 : c - b
                 when 3 then c * b / 255
                 else b == 255 ? 255 : limit(c * 255 / (255 - b))
                 end
          out |= (c + (made - c) * a / 255) << shift
        end
        out
      end
    end

    def save(path, bmp)
      bmp.to_file(path.tr('\\', '/'))
      0
    end
  end
end
