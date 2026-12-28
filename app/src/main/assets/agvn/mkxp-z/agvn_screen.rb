# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# Graphics.resize_screen on a phone. mkxp-z works out the picture's box and the mouse's scale when its window changes
# size, which on a PC follows a game's new size at once. A phone's window is the whole screen and stays so: a game that
# set 1280x704 at its start kept the box and the mouse of 544x416, a narrow picture and taps that landed beside what
# they touched, until the phone was turned (report of 05/12/2026). Setting fixed_aspect_ratio to what it already is
# makes mkxp-z work both out again.
# Loaded by every Ruby mkxp-z is built with: no syntax newer than Ruby 1.8.
class << Graphics
  if method_defined?(:resize_screen) && method_defined?(:fixed_aspect_ratio=)
    alias_method :agvn_screen_resize, :resize_screen

    def resize_screen(*args)
      result = agvn_screen_resize(*args)
      self.fixed_aspect_ratio = fixed_aspect_ratio
      result
    end
  end
end
