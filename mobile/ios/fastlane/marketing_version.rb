require "rubygems"

# Decides which marketing version (CFBundleShortVersionString) the beta lane
# uploads. No fastlane calls in here, so Tests/marketing_version_test.rb can run
# it on its own.
module MarketingVersion
  module_function

  # project - MARKETING_VERSION from project.yml: the lowest version to ship.
  # closed  - highest version App Store Connect reports as closed, or nil.
  # trains  - every version that already has a build on App Store Connect.
  #
  # Keeps uploading to the highest known version while it is open, and opens the
  # next minor version once that one is closed.
  def resolve(project:, closed: nil, trains: [])
    highest = ([project] + trains).compact.map { |v| Gem::Version.new(v.to_s) }.max
    return highest.to_s if closed.nil? || highest > Gem::Version.new(closed.to_s)

    next_minor(closed)
  end

  def next_minor(version)
    major, minor = Gem::Version.new(version.to_s).segments
    "#{major}.#{minor.to_i + 1}.0"
  end

  # True when Apple refused an upload because its marketing version is closed.
  def closed_error?(message)
    message.to_s.match?(/previously approved version|closed for new build submissions|train version .* is closed/i)
  end

  # The version to retry with after such a refusal: above both the version that
  # was refused and any version Apple names in the message.
  def after_rejection(attempted, message)
    named = message.to_s.scan(/version\s*[\["“]+(\d+(?:\.\d+){1,2})[\]"”]/i).flatten
    next_minor(([attempted] + named).map { |v| Gem::Version.new(v.to_s) }.max)
  end
end
