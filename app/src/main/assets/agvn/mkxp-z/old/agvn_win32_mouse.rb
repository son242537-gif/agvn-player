# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded by mkxp-z (Ruby 1.8.7 or 1.9.3) after agvn_win32_input.rb,
# before the game's scripts. The same as ../agvn_win32_mouse.rb, in the Ruby the old ones read.
# - CAMouse (System/CAMouse.dll), a mouse DLL scripts ship: it hooks the game's window and gives its handle and the
#   wheel. Here it gives the game's window (AgvnScreen's 42, as FindWindow does) and no wheel turn; its hooks have
#   nothing to do: mkxp-z reads the touches.
# - ShowCursor returns the cursor's count, as Windows does. win32_wrap.rb's returned whether the cursor shows, a 1 or a
#   0, so "ShowCursor(0) while ShowCursor(0) >= 0", the way a script hides the cursor, never ended.
module Win32API_Impl
  module CAMouse
    class GetWindowHandle
      def call(_args)
        defined?(AgvnScreen) ? AgvnScreen::GAME : 42
      end
    end

    class GetWheelDelta
      def call(_args)
        0
      end
    end
    DisposeHook = GetWheelDelta
    RegenerationHook = GetWheelDelta
  end

  module User32
    class ShowCursor
      def initialize
        @cursor_count = 0
      end

      def call(args)
        show = args[0]
        show = show != 0 if show.is_a?(Integer)
        @cursor_count += show ? 1 : -1
        Graphics.show_cursor = @cursor_count >= 0 if Graphics.respond_to?(:show_cursor=)
        @cursor_count
      end
    end
  end
end
