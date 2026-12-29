require "json"

package = JSON.parse(File.read(File.join(__dir__, "package.json")))

Pod::Spec.new do |s|
  s.name         = "react-native-upshotsdk"
  s.version      = package["version"]
  s.summary      = package["description"]
  s.description  = <<-DESC
                  react-native-upshot
                   DESC
  s.homepage     = "http://www.upshot.ai/"
  s.documentation_url = "http://www.upshot.ai/documentation/sdk/recatNative/"
  s.social_media_url = "https://twitter.com/upshot_ai"
  s.license      = { :type => "MIT", :file => "LICENSE" }
  s.authors      = { "Upshot" => "developer@upshot.ai" }
  # The Upshot iOS SDK 2.0 needs iOS 15.0; a newer React Native minimum wins.
  rn_min_ios     = respond_to?(:min_ios_version_supported, true) ? min_ios_version_supported : "15.0"
  s.platforms    = { :ios => [rn_min_ios, "15.0"].max_by { |v| Gem::Version.new(v) } }
  s.source       = { :git => package["repository"]["url"], :tag => "#{s.version}" }

  s.source_files = "ios/**/*.{h,m,mm}"
  s.requires_arc = true
  s.frameworks   = "CoreLocation", "UserNotifications"

  s.dependency "Upshot", "1.7"
  s.dependency "UpshotPush", "1.0.0"

  # Adds React-Core and, when the New Architecture is enabled, the codegen / TurboModule
  # dependencies.
  if respond_to?(:install_modules_dependencies, true)
    install_modules_dependencies(s)
  else
    s.dependency "React-Core"
  end
end
