# Copyright (c) 2026 agvn.io. GPL-2.0-or-later, as the code agvn_images.rb names. Loaded by mkxp-z after that file.
# The functions of tktk_bitmap (hn_rg_bitmap is another name of it) and bado_bmp; a bitmap comes as its object_id.
# Not here, so 0 as before: GetAddress (a pixel's place in memory) and ChangeSize.
module AgvnImages
  class << self
    def clip_mask(bmp, mask, x, y, keep_outside)
      to = pixels(bmp)
      from = pixels(mask)
      w = bmp.width
      mw = mask.width
      mh = mask.height
      to.each_index do |i|
        mx = i % w - x
        my = i / w - y
        if mx >= 0 && my >= 0 && mx < mw && my < mh
          a = from[my * mw + mx] >> 24
          next if a == 255
        else
          next if keep_outside
          a = 0
        end
        p = to[i]
        to[i] = (p & 0xffffff) | (a == 0 ? 0 : ((p >> 24) * a + 127) / 255 << 24)
      end
      paint(bmp, to)
    end

    def tone(bmp, *change)
      red, green, blue = [0, 1, 2].map { |k| (0..255).map { |c| limit(c + change[k]) << (8 * k) } }
      paint(bmp, pixels(bmp).map do |p|
        red[p & 255] | green[(p >> 8) & 255] | blue[(p >> 16) & 255] | (p & 0xff000000)
      end)
    end

    def mosaic(bmp, x, y, w, h, mw, mh)
      left = [x, 0].max
      top = [y, 0].max
      right = [x + w, bmp.width].min
      bottom = [y + h, bmp.height].min
      return 0 if mw < 1 || mh < 1 || left >= right || top >= bottom
      all = pixels(bmp)
      out = all.dup # a slice of {all} shares its memory, and writing to {all} then would copy it every time
      top.step(bottom - 1, mh) do |by|
        left.step(right - 1, mw) do |bx|
          wide = [mw, right - bx].min
          rows = (by...[by + mh, bottom].min).map { |line| line * bmp.width + bx }
          a = r = g = b = 0
          rows.each do |at|
            all[at, wide].each do |p|
              k = p >> 24
              a += k
              r += (p & 255) * k
              g += ((p >> 8) & 255) * k
              b += ((p >> 16) & 255) * k
            end
          end
          p = a == 0 ? 0 : (r / a) | (g / a << 8) | (b / a << 16) | (a / (wide * rows.size) << 24)
          rows.each { |at| out[at, wide] = [p] * wide }
        end
      end
      paint(bmp, out)
    end

    # Windows keeps a bitmap's rows from the bottom up, each pixel as blue, green, red, alpha; its own inverse
    def windows(pixels, w)
      rows = []
      (pixels.size / w - 1).downto(0) { |y| rows.concat(pixels[y * w, w]) }
      rows.map { |p| (p & 0xff00ff00) | ((p & 255) << 16) | ((p >> 16) & 255) }
    end

    # Writes {bytes} over the start of the script's buffer, whatever encoding it has
    def into(buf, bytes)
      return -1 unless buf.is_a?(String) && buf.bytesize >= bytes.bytesize
      kept = buf.respond_to?(:encoding) ? buf.encoding : nil
      buf.force_encoding('ASCII-8BIT') if kept
      buf[0, bytes.bytesize] = bytes
      buf.force_encoding(kept) if kept
      0
    end

    # {src}'s part turned by {degrees} against the clock around the middle of {dst}, which it replaces
    def rotate(dst, src, sx, sy, sw, sh, degrees, zoom_x, zoom_y)
      return 0 if zoom_x == 0 || zoom_y == 0
      from = pixels(src)
      cos = Math.cos(degrees * Math::PI / 180)
      sin = Math.sin(degrees * Math::PI / 180)
      out = []
      dst.height.times do |y|
        px = 0.5 - dst.width / 2.0
        py = y + 0.5 - dst.height / 2.0
        fx = (px * cos - py * sin) / zoom_x + sw / 2.0
        fy = (px * sin + py * cos) / zoom_y + sh / 2.0
        dst.width.times do |x|
          ux = (fx + x * cos / zoom_x).floor
          uy = (fy + x * sin / zoom_y).floor
          inside = ux >= 0 && uy >= 0 && ux < sw && uy < sh && sx + ux < src.width && sy + uy < src.height
          out << (inside ? from[(sy + uy) * src.width + sx + ux] : 0)
        end
      end
      paint(dst, out)
      1
    end
  end
end

[:Tktk_bitmap, :Hn_rg_bitmap].each do |dll|
  i = AgvnImages
  i.stand_in(dll, :InvertColor) { |b| i.paint(i.bitmap(b), i.pixels(i.bitmap(b)).map { |p| p ^ 0xffffff }) }
  # The engine's blur, run until it spreads as far as a mean over {radius} pixels each way
  i.stand_in(dll, :Blur) { |b, radius| [radius * (radius + 1) / 2, 60].min.times { i.bitmap(b).blur } && 0 }
  i.stand_in(dll, :ChangeTone) { |b, red, green, blue| i.tone(i.bitmap(b), red, green, blue) }
  i.stand_in(dll, :Mosaic) { |b, x, y, w, h, mw, mh| i.mosaic(i.bitmap(b), x, y, w, h, mw, mh) }
  i.stand_in(dll, :ClipMask) { |b, mask, x, y, outer| i.clip_mask(i.bitmap(b), i.bitmap(mask), x, y, outer.to_i != 0) }
  i.stand_in(dll, :BlendBlt) do |b, x, y, src, sx, sy, sw, sh, mode, opacity|
    i.blend(i.bitmap(b), x, y, i.bitmap(src), sx, sy, sw, sh, mode, opacity)
  end
  i.stand_in(dll, :GetPixelData) do |b, buf|
    i.into(buf, i.windows(i.pixels(i.bitmap(b)), i.bitmap(b).width).pack('V*'))
  end
  i.stand_in(dll, :SetPixelData) do |b, data|
    to = i.bitmap(b)
    size = to.width * to.height
    data.bytesize < size * 4 ? -1 : i.paint(to, i.windows(data.unpack("V#{size}"), to.width))
  end
  i.stand_in(dll, :PngSaveA) { |path, b| i.save(path, i.bitmap(b)) }
end

AgvnImages.stand_in(:Bado_bmp, :Bilinear, 0) do |to, from, _w, _h, sx, sy, sw, sh|
  dst = AgvnImages.bitmap(to)
  src = AgvnImages.bitmap(from)
  next 0 if dst.equal?(src)
  dst.clear
  dst.stretch_blt(dst.rect, src, Rect.new(sx, sy, sw, sh))
  1
end
AgvnImages.stand_in(:Bado_bmp, :Rotate, 0) do |to, from, _w, _h, sx, sy, sw, sh, degrees, zoom_x, zoom_y|
  AgvnImages.rotate(AgvnImages.bitmap(to), AgvnImages.bitmap(from), sx, sy, sw, sh, degrees,
                    zoom_x / 1000.0, zoom_y / 1000.0)
end
