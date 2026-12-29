# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# How the picture is enlarged to the phone's screen, picked in the menu of a game that runs (AgvnRgssScaling): the
# player sees the way picked at once. A game starts with the one kept for it, which mkxp.json gives. For another, the app
# writes a file (AGVN_RGSS_SCALING_FILE) one byte longer than mkxp-z's number for it, 0 to 4: File.size? answers nil
# for an empty file as for a missing one.
# Loaded by every Ruby mkxp-z is built with: no syntax newer than Ruby 1.8.
module AgvnScaling
  # the file is looked at every 12th update: five times a second at 60 frames
  EVERY = 12
  @file = ENV['AGVN_RGSS_SCALING_FILE']
  @updates = 0
  @size = nil

  def self.look
    @updates = (@updates + 1) % EVERY
    return if @updates != 0 || @file.nil?
    size = File.size?(@file)
    return if size.nil? || size == @size # a way a script of the game sets itself stays until the player picks
    @size = size
    Graphics.smooth_scaling = size - 1
  end
end

class << Graphics
  if method_defined?(:smooth_scaling=)
    alias_method :agvn_scaling_update, :update

    def update(*args)
      AgvnScaling.look
      agvn_scaling_update(*args)
    end
  end
end
