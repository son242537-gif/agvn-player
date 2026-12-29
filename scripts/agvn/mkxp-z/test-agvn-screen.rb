# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks app/src/main/assets/agvn/mkxp-z/agvn_screen.rb (a game's own size on a phone) on a PC, with any Ruby:
#   ruby scripts/agvn/mkxp-z/test-agvn-screen.rb
# Graphics here does what mkxp-z's graphics.cpp does in the phone's full-screen window, 2652x1156: resize_screen
# changes the game's size only, and the picture's box and the mouse's scale are worked out when a window changes size,
# which this one never does, or when fixed_aspect_ratio is set. Written for Ruby 1.8: no syntax newer than that.
SCRIPT = File.expand_path('../../../app/src/main/assets/agvn/mkxp-z/agvn_screen.rb', File.dirname(File.expand_path(__FILE__)))
$failures = 0

def check(what, got, want)
  puts "#{got == want ? 'ok  ' : 'FAIL'} #{what}#{got == want ? '' : ": #{got.inspect}, want #{want.inspect}"}"
  $failures += 1 unless got == want
end

module Graphics
  WINDOW = [2652, 1156]
  @size = [544, 416]
  @fixed = true
  class << self
    attr_reader :size, :box

    def resize_screen(width, height)
      @size = [width, height]
      :resized
    end

    def fixed_aspect_ratio
      @fixed
    end

    def fixed_aspect_ratio=(value)
      @fixed = value
      w, h = WINDOW
      if value
        ratio = @size[0].to_f / @size[1]
        ratio > w.to_f / h ? h = (w / ratio).to_i : w = (h * ratio).to_i
      end
      @box = [(WINDOW[0] - w) / 2, (WINDOW[1] - h) / 2, w, h]
    end

    # the game's point under a point of the screen, as input.cpp works it out
    def mouse(x, y)
      [((x - @box[0]) * (@size[0].to_f / @box[2])).to_i, ((y - @box[1]) * (@size[1].to_f / @box[3])).to_i]
    end
  end
  self.fixed_aspect_ratio = true # mkxp-z's start
end

check 'mkxp-z starts with the box of 544x416', Graphics.box, [570, 0, 1511, 1156]
Graphics.resize_screen(1280, 704)
check 'and keeps it for a game that sets its own size', Graphics.box, [570, 0, 1511, 1156]
load SCRIPT
check 'resize_screen answers as before', Graphics.resize_screen(1280, 704), :resized
check 'the picture has the box of the new size', Graphics.box, [275, 0, 2101, 1156]
check 'a tap in the middle is the middle of the game', Graphics.mouse(1326, 578), [640, 352]
check 'a tap on the picture\'s left edge is the game\'s', Graphics.mouse(275, 0), [0, 0]
check 'the ratio stays kept', Graphics.fixed_aspect_ratio, true
Graphics.fixed_aspect_ratio = false # "Toàn màn hình": the picture fills the screen
Graphics.resize_screen(640, 480)
check 'a stretched picture stays stretched', [Graphics.fixed_aspect_ratio, Graphics.box], [false, [0, 0, 2652, 1156]]
check 'and its taps have the new size\'s scale', Graphics.mouse(2651, 1155), [639, 479]

old = Module.new # an mkxp-z without these: the script leaves it alone
Object.send(:remove_const, :Graphics)
Graphics = old
load SCRIPT
check 'an engine without resize_screen is left as it is', Graphics.respond_to?(:resize_screen), false

puts($failures == 0 ? 'all passed' : "#{$failures} failed")
exit($failures == 0 ? 0 : 1)
