# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# "Tua nhanh": while the player holds or locks the key, the game runs two to four of its steps for each picture drawn.
# RGSS moves a game one step per Graphics.update, which also draws and waits for the screen. While the app's flag file
# is there (AGVN_RGSS_FAST_FILE, made and removed by AgvnRgssActivity), as many bytes long as the steps for a picture,
# only one update in that many draws and the others return at once, so the game's own loop turns that much faster;
# Graphics.frame_count still counts each, as scripts time things by it, and Graphics.wait waits that much shorter.
# Sound keeps its speed.
# Loaded before every other script that wraps Graphics.update, so theirs (the keys' state, the frame counter) still
# run on every turn.
module AgvnFast
  MOST = 4
  # the flag is looked at every 6th update: ten times a second at 60 frames
  EVERY = 6
  @file = ENV['AGVN_RGSS_FAST_FILE']
  @turn = 0
  @looked = 0
  @speed = 1

  # the steps for each picture drawn: the flag file's size, 1 without it
  def self.speed
    return 1 if @file.nil? || @file.empty?
    @looked += 1
    if @looked >= EVERY
      @looked = 0
      @speed = [File.size?(@file) || 1, MOST].min
    end
    @speed
  end

  # true for an update whose drawing is left out
  def self.skip?
    @turn = (@turn + 1) % speed
    @turn != 0
  end

  # the frames Graphics.wait waits for
  def self.wait(frames)
    return frames unless frames.is_a?(Integer) && frames > 1
    (frames + @speed - 1) / @speed
  end
end

class << Graphics
  alias_method :agvn_fast_update, :update

  def update(*args)
    if AgvnFast.skip?
      self.frame_count += 1 if respond_to?(:frame_count=)
      return nil
    end
    agvn_fast_update(*args)
  end

  if method_defined?(:wait)
    alias_method :agvn_fast_wait, :wait

    def wait(frames, *rest)
      agvn_fast_wait(AgvnFast.wait(frames), *rest)
    end
  end
end
