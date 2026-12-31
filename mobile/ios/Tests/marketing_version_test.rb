# The version the TestFlight lane uploads. Plain Ruby, run by Tests/run.sh.
require_relative "../fastlane/marketing_version"

$failures = 0
def check(label, actual, expected)
  ok = actual == expected
  $failures += 1 unless ok
  puts "  #{ok ? 'PASS' : 'FAIL'} #{label}#{" (got #{actual.inspect}, wanted #{expected.inspect})" unless ok}"
end

M = MarketingVersion
check "uses project.yml when it is the highest", M.resolve(project: "3.1.0", closed: "2.1", trains: ["2.3.0", "3.0.0"]), "3.1.0"
check "stays on the open version", M.resolve(project: "3.1.0", closed: "2.1", trains: ["3.1.0"]), "3.1.0"
check "opens the next version once approved", M.resolve(project: "3.1.0", closed: "3.1", trains: ["3.1.0"]), "3.2.0"
check "then stays on that one", M.resolve(project: "3.1.0", closed: "3.1.0", trains: ["3.1.0", "3.2.0"]), "3.2.0"
check "never goes below a version already uploaded", M.resolve(project: "2.3.0", closed: "2.1", trains: ["3.0.0"]), "3.0.0"
check "compares numerically", M.resolve(project: "3.9.0", closed: "3.9.0", trains: ["3.10.0"]), "3.10.0"
check "minor versions pass 9", M.next_minor("3.9.4"), "3.10.0"
check "works when App Store Connect cannot be read", M.resolve(project: "3.1.0"), "3.1.0"

# Both wordings are from the upload Apple refused on 2026-12-31.
approved = "The value for key CFBundleShortVersionString [2.3.0] in the Info.plist file must contain a higher version than that of the previously approved version [3.0.0]."
closed = "Invalid Version. The build with the version “3.0.0” can’t be imported because a later version has been closed for new build submissions."
check "recognises the approved-version refusal", M.closed_error?(approved), true
check "recognises the closed-version refusal", M.closed_error?(closed), true
check "recognises the closed-train refusal", M.closed_error?("Invalid Pre-Release Train. The train version '1.8.0' is closed for new build submissions"), true
check "ignores other upload errors", M.closed_error?("The bundle version must be higher than the previously uploaded version: '27'"), false
check "retries above the version Apple names", M.after_rejection("2.3.0", approved), "3.1.0"
check "retries above it from the short message too", M.after_rejection("2.3.0", closed), "3.1.0"
check "retries above the attempt when none is named", M.after_rejection("3.1.0", "closed"), "3.2.0"

exit($failures.zero? ? 0 : 1)
