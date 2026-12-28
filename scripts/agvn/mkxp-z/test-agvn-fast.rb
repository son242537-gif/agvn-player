# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks app/src/main/assets/agvn/mkxp-z/agvn_fast.rb ("Tua nhanh") on a PC with Ruby 3.1 or newer:
#   ruby scripts/agvn/mkxp-z/test-agvn-fast.rb
# The game's loop here is RGSS's: Graphics.update once a step. The app's flag file is as many bytes long as the speed:
# while it is there, one update in that many draws. A script that wraps Graphics.update after agvn_fast.rb still runs
# on every step.
require 'tmpdir'

ASSETS = File.expand_path('../../../app/src/main/assets/agvn/mkxp-z', __dir__)
$failures = 0

def check(what, ok)
  puts "#{ok ? 'ok  ' : 'FAIL'} #{what}"
  $failures += 1 unless ok
end

module Graphics # mkxp-z's: update draws, frame_count counts the frames, wait draws that many
  @drawn = 0
  @count = 0
  @waited = []
  class << self
    attr_accessor :frame_count, :drawn, :waited
    def update
      @drawn += 1
      @count += 1
    end

    def frame_count = @count
    def frame_count=(n)
      @count = n
    end

    def wait(frames) = @waited << frames
  end
end

Dir.mktmpdir do |dir|
  flag = File.join(dir, 'fast')
  ENV['AGVN_RGSS_FAST_FILE'] = flag
  load File.join(ASSETS, 'agvn_fast.rb')

  $steps = 0
  class << Graphics # a later script's wrap, as agvn_win32_input.rb and agvn_fps.rb have
    alias_method :later_update, :update
    def update(*args)
      later_update(*args)
      $steps += 1
    end
  end

  60.times { Graphics.update }
  check 'without the flag every update draws', Graphics.drawn == 60 && Graphics.frame_count == 60
  Graphics.wait(30)
  check 'and Graphics.wait waits as asked', Graphics.waited == [30]

  [3, 2, 4].each do |speed| # another speed picked while it is on
    File.write(flag, 'x' * speed)
    12.times { Graphics.update } # the flag is seen within a tenth of a second
    before = [Graphics.drawn, Graphics.frame_count, $steps]
    300.times { Graphics.update }
    check "x#{speed}: one update in #{speed} draws", Graphics.drawn - before[0] == 300 / speed
    check "x#{speed}: the frame count goes on with every step", Graphics.frame_count - before[1] == 300
    check "x#{speed}: a later wrap of Graphics.update runs on every step", $steps - before[2] == 300
    Graphics.wait(30)
    Graphics.wait(1)
    check "x#{speed}: Graphics.wait waits that much shorter, never less than a frame",
          Graphics.waited.last(2) == [(30.0 / speed).ceil, 1]
  end

  File.delete(flag)
  12.times { Graphics.update }
  before = Graphics.drawn
  60.times { Graphics.update }
  check 'released: every update draws again', Graphics.drawn - before == 60
  Graphics.wait(30)
  check 'released: Graphics.wait as asked', Graphics.waited.last == 30
end

ENV.delete('AGVN_RGSS_FAST_FILE')
exit($failures.zero? ? 0 : 1)
