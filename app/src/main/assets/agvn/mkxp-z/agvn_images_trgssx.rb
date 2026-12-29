# Copyright (c) 2026 agvn.io. GPL-2.0-or-later, as the code agvn_images.rb names. Loaded by mkxp-z after that file.
# The picture functions of TRGSSX.dll; a bitmap comes as its object_id, width and height in C's longs. Its functions
# that write or measure text, and ClipBlt, are not here. A script that tries the DLL inside a rescue has a way of its
# own for all of them, text too, so it is still told that the DLL does not load (agvn_win32.rb); the others got 0 from
# every function until now, and still do from those.
# Shapes are worked out here and laid on the picture in one go: hard edges, corners as the PS Vita port draws them.
module AgvnImages
  SRCCOPY = 0xcc0020
  NOTSRCCOPY = 0x330008
  @settings = {}

  class << self
    attr_reader :settings

    # {src}'s colours put into {dst}'s with a raster operation of Windows, bit by bit; alpha only comes with a copy
    def rop(dst, dx, dy, w, h, src, sx, sy, code)
      each_pair(dst, dx, dy, src, sx, sy, w, h) do |d, s|
        made = case code
               when 0xee0086 then d | s
               when 0x8800c6 then d & s
               when 0x660046 then d ^ s
               when 0x440328 then s & ~d
               when NOTSRCCOPY then ~s
               when 0x1100a6 then ~(d | s)
               else s
               end
        (made & 0xffffff) | ((code == SRCCOPY || code == NOTSRCCOPY ? s : d) & 0xff000000)
      end
    end

    # Leans to the right for a slope over 0, in degrees: a row at a time
    def skew(dst, dx, dy, src, sx, sy, sw, sh, slope, opacity)
      return -1 if dst.equal?(src)
      slope = [[slope, -89].max, 89].min
      wide = sh * Math.tan(slope.abs * Math::PI / 180)
      sh.times do |i|
        shift = slope >= 0 ? wide - wide * i / sh : wide * i / sh
        dst.blt(dx + shift.round, dy + i, src, Rect.new(sx, sy + i, sw, 1), opacity)
      end
      0
    end

    # The corners a script packed as C's longs, x then y
    def corners(packed, count)
      flat = packed.unpack(packed.bytesize >= count * 16 ? 'q*' : 'l*')
      (0...count).map { |k| [flat[k * 2].to_f, flat[k * 2 + 1].to_f] }
    end

    # {count} corners around {x}, {y}, the first on top
    def regular(x, y, r, count)
      return [] if count < 3
      (0...count).map do |k|
        angle = Math::PI * 2 * k / count - Math::PI / 2
        [x + r * Math.cos(angle), y + r * Math.sin(angle)]
      end
    end

    # A line as the four corners of its rectangle
    def line(a, b, width)
      half = [width, 1].max / 2.0
      dx = b[0] - a[0]
      dy = b[1] - a[1]
      long = Math.sqrt(dx * dx + dy * dy)
      return [] if long == 0
      dx = dx / long * half
      dy = dy / long * half
      [[a[0] - dx / 2 - dy, a[1] - dy / 2 + dx], [b[0] + dx / 2 - dy, b[1] + dy / 2 + dx],
       [b[0] + dx / 2 + dy, b[1] + dy / 2 - dx], [a[0] - dx / 2 + dy, a[1] - dy / 2 - dx]]
    end

    def outline(points, width)
      points.each_index.map { |k| line(points[k], points[(k + 1) % points.size], width) }
    end

    # Fills the {shapes} on {dst} with {argb}, on the way to {outer} from a shape's middle to its farthest corner
    def fill(dst, shapes, argb, outer = argb)
      shapes = shapes.reject { |s| s.size < 3 }
      all = shapes.inject([]) { |sum, s| sum + s }
      return 0 if all.empty?
      xs = all.map { |p| p[0] }
      ys = all.map { |p| p[1] }
      left = [xs.min.floor, 0].max
      top = [ys.min.floor, 0].max
      w = [xs.max.ceil + 1, dst.width].min - left
      h = [ys.max.ceil + 1, dst.height].min - top
      return 0 if w <= 0 || h <= 0
      colours = ramp(argb, outer)
      sheet = [0] * (w * h)
      shapes.each { |s| fill_one(sheet, w, h, s.map { |x, y| [x - left, y - top] }, colours) }
      layer = Bitmap.new(w, h)
      paint(layer, sheet)
      dst.blt(left, top, layer, layer.rect)
      layer.dispose
      0
    end

    private

    # 256 pixels from one ARGB colour to another, or one when they are the same
    def ramp(from, to)
      from &= 0xffffffff
      to &= 0xffffffff
      (0..(from == to ? 0 : 255)).map do |t|
        a, r, g, b = [24, 16, 8, 0].map do |shift|
          c = (from >> shift) & 255
          c + ((((to >> shift) & 255) - c) * t / 255.0).round
        end
        a << 24 | b << 16 | g << 8 | r
      end
    end

    def fill_one(sheet, w, h, shape, colours)
      mx = shape.inject(0.0) { |sum, p| sum + p[0] } / shape.size
      my = shape.inject(0.0) { |sum, p| sum + p[1] } / shape.size
      reach = shape.map { |x, y| Math.sqrt((x - mx)**2 + (y - my)**2) }.max
      h.times do |y|
        at = y + 0.5
        cuts = []
        shape.each_with_index do |a, k|
          b = shape[(k + 1) % shape.size]
          cuts << a[0] + (at - a[1]) * (b[0] - a[0]) / (b[1] - a[1]) if (a[1] <= at) != (b[1] <= at)
        end
        cuts.sort.each_slice(2) do |from, to|
          x0 = [(from - 0.5).ceil, 0].max
          x1 = [(to - 0.5).floor, w - 1].min
          next if x1 < x0
          if colours.size == 1
            sheet[y * w + x0, x1 - x0 + 1] = colours * (x1 - x0 + 1)
          else
            (x0..x1).each do |x|
              far = Math.sqrt((x + 0.5 - mx)**2 + (at - my)**2) / reach
              sheet[y * w + x] = colours[(far > 1 ? 1 : far) * 255]
            end
          end
        end
      end
    end
  end

  i = self
  stand_in(:TRGSSX, :DllGetVersion) { 110 }
  %w[InterpolationMode SmoothingMode].each do |name| # kept for the script; the engine smooths as the player set it
    stand_in(:TRGSSX, "Get#{name}") { i.settings[name] || 0 }
    stand_in(:TRGSSX, "Set#{name}") { |mode| (i.settings[name] = mode) && 0 }
  end
  stand_in(:TRGSSX, :BlendBlt) do |to, x, y, w, h, src, sx, sy, mode|
    i.blend(i.bitmap(to), x, y, i.bitmap(src), sx, sy, w, h, mode, 255)
  end
  stand_in(:TRGSSX, :RopBlt) do |to, x, y, w, h, src, sx, sy, code|
    i.rop(i.bitmap(to), x, y, w, h, i.bitmap(src), sx, sy, code)
  end
  stand_in(:TRGSSX, :StretchBltR) do |to, x, y, w, h, src, sx, sy, sw, sh, opacity|
    dst = i.bitmap(to)
    from = i.bitmap(src)
    next -1 if dst.equal?(from)
    dst.stretch_blt(Rect.new(x, y, w, h), from, Rect.new(sx, sy, sw, sh), i.limit(opacity))
    0
  end
  stand_in(:TRGSSX, :SkewBltR) do |to, x, y, src, sx, sy, sw, sh, slope, opacity|
    i.skew(i.bitmap(to), x, y, i.bitmap(src), sx, sy, sw, sh, slope, i.limit(opacity))
  end
  stand_in(:TRGSSX, :DrawPolygon) do |to, points, n, argb, width|
    i.fill(i.bitmap(to), i.outline(i.corners(points, n), width), argb)
  end
  stand_in(:TRGSSX, :FillPolygon) do |to, points, n, middle, edge|
    i.fill(i.bitmap(to), [i.corners(points, n)], middle, edge)
  end
  stand_in(:TRGSSX, :DrawRegularPolygon) do |to, x, y, r, n, argb, width|
    i.fill(i.bitmap(to), i.outline(i.regular(x, y, r, n), width), argb)
  end
  stand_in(:TRGSSX, :FillRegularPolygon) do |to, x, y, r, n, middle, edge|
    i.fill(i.bitmap(to), [i.regular(x, y, r, n)], middle, edge)
  end
  stand_in(:TRGSSX, :DrawSpoke) do |to, x, y, r, n, argb, width|
    i.fill(i.bitmap(to), i.regular(x, y, r, n).map { |corner| i.line([x, y], corner, width) }, argb)
  end
  stand_in(:TRGSSX, :SaveToBitmapA) { |path, b| i.save(path, i.bitmap(b)) }
end
