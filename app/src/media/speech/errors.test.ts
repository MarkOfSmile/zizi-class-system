import {
  isSpeechCanceled,
  SPEECH_CANCELED_CODE,
  SpeechError,
  speechErrorMessage,
} from './errors';

describe('isSpeechCanceled', () => {
  it('识别 SpeechError 取消与腾讯取消码', () => {
    expect(isSpeechCanceled(new SpeechError('canceled', '取消'))).toBe(true);
    expect(isSpeechCanceled({ code: SPEECH_CANCELED_CODE })).toBe(true);
    expect(isSpeechCanceled({ code: String(SPEECH_CANCELED_CODE) })).toBe(true);
    expect(isSpeechCanceled({ code: 'SOECANCELERROR' })).toBe(true);
    expect(isSpeechCanceled(new SpeechError('service', '失败', 2006))).toBe(false);
    expect(isSpeechCanceled(new Error('普通错误'))).toBe(false);
  });
});

describe('speechErrorMessage', () => {
  it('不支持与权限提示', () => {
    expect(speechErrorMessage(new SpeechError('unsupported', 'x')))
      .toBe('当前设备暂不支持朗读评测');
    expect(speechErrorMessage(new SpeechError('permission', 'x')))
      .toBe('请在系统设置中允许使用麦克风后重试');
  });

  it('没听清与取消都提示重试', () => {
    expect(speechErrorMessage(new SpeechError('no-speech', 'x')))
      .toBe('没听清，再试一次');
    expect(speechErrorMessage(new SpeechError('canceled', 'x')))
      .toBe('没听清，再试一次');
    expect(speechErrorMessage({ code: SPEECH_CANCELED_CODE }))
      .toBe('没听清，再试一次');
  });

  it('其余错误提示评分服务不可用', () => {
    expect(speechErrorMessage(new SpeechError('service', 'x')))
      .toBe('评分服务暂时不可用，请重试');
    expect(speechErrorMessage(new Error('网络错误')))
      .toBe('评分服务暂时不可用，请重试');
    expect(speechErrorMessage('unknown'))
      .toBe('评分服务暂时不可用，请重试');
  });
});
