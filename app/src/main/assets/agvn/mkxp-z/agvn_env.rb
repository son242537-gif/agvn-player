# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# Windows' folder variables, which a phone does not have. A sound script joined ENV['CommonProgramFiles'] with a name,
# got nil and stopped the game as it opened ("no implicit conversion of nil into String", report of 16/12/2026).
# They name the folders of the Windows drive the app has for the game (AGVN_RGSS_DRIVE_C), the ones the game sees when
# it runs in Windows: a file a script keeps in %APPDATA%/Game is the same one on both ways of running.
# ProgramFiles is the (x86) one, as every 32-bit program, so every RPG Maker game, sees it. RGSS's Ruby sets HOME.
# USERNAME and COMPUTERNAME are what Wine calls the player and the phone; RGSS's Ruby sets USER to the first.
# A variable the phone has stays as it is. A name is found in any letter case, as on Windows: scripts write APPDATA,
# AppData and appdata.
# Loaded by every Ruby mkxp-z is built with: no syntax newer than Ruby 1.8.
module AgvnEnv
  USER = '/users/xuser' # ImageFs.USER
  X86 = '/Program Files (x86)'
  TEMP = USER + '/AppData/Local/Temp'
  FOLDERS = {
    'SystemDrive' => '', 'HOMEDRIVE' => '', 'SystemRoot' => '/windows', 'windir' => '/windows',
    'ProgramFiles' => X86, 'ProgramFiles(x86)' => X86, 'ProgramW6432' => '/Program Files',
    'CommonProgramFiles' => X86 + '/Common Files', 'CommonProgramFiles(x86)' => X86 + '/Common Files',
    'CommonProgramW6432' => '/Program Files/Common Files',
    'ProgramData' => '/ProgramData', 'ALLUSERSPROFILE' => '/ProgramData', 'PUBLIC' => '/users/Public',
    'USERPROFILE' => USER, 'HOME' => USER, 'APPDATA' => USER + '/AppData/Roaming',
    'LOCALAPPDATA' => USER + '/AppData/Local', 'TEMP' => TEMP, 'TMP' => TEMP
  }
  NAMES = {'USERNAME' => 'xuser', 'USER' => 'xuser', 'COMPUTERNAME' => 'LOCALHOST'}

  def self.set(drive)
    FOLDERS.each do |name, path|
      next if ENV[name]
      ENV[name] = drive + path
      begin
        Dir.mkdir(drive + path) unless File.directory?(drive + path) # a new drive has them all but ProgramData
      rescue SystemCallError
        nil # the script gets its own error, if it needs the folder
      end
    end
    ENV['HOMEPATH'] ||= USER # what follows HOMEDRIVE
  end
end

class << ENV
  alias_method :agvn_env_get, :[]

  def [](name)
    value = agvn_env_get(name)
    return value if value
    same = keys.find { |key| key.casecmp(name) == 0 }
    same && agvn_env_get(same)
  end
end

AgvnEnv::NAMES.each { |name, value| ENV[name] ||= value }
AgvnEnv.set(ENV['AGVN_RGSS_DRIVE_C']) if ENV['AGVN_RGSS_DRIVE_C']
