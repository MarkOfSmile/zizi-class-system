Pod::Spec.new do |s|
  s.name           = 'ClassbuddySpeech'
  s.version        = '0.1.0'
  s.summary        = 'zizi英语 iOS 端腾讯云口语评测（新版）SDK 封装'
  s.description    = '把 QCloudSOE 的实时口语评测封装为 Expo 原生模块；PCM 由 JS 侧采集后送入，模块不保存任何密钥。'
  s.license        = { :type => 'MIT' }
  s.author         = 'class-system'
  s.homepage       = 'https://class-system.local/classbuddy-speech'
  s.platforms      = { :ios => '15.1' }
  s.source         = { :git => 'https://class-system.local/classbuddy-speech.git', :tag => s.version.to_s }
  s.swift_version  = '5.9'
  s.static_framework = true

  s.dependency 'ExpoModulesCore'
  s.dependency 'QCloudSOE', '2.0.12'

  s.pod_target_xcconfig = {
    'DEFINES_MODULE' => 'YES',
    'SWIFT_COMPILATION_MODE' => 'wholemodule'
  }

  s.source_files = '*.swift'
end
