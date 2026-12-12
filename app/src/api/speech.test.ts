import { ApiError } from './client';
import {
  parseReadingResult,
  speechAttemptErrorMessage,
  SPEECH_NO_SPEECH_MESSAGE,
  SPEECH_UNAVAILABLE_MESSAGE,
  SPEECH_UNSUPPORTED_MESSAGE,
} from './speech';
import { SpeechError } from '../media/speech/errors';

const RAW_RESULT = {
  SuggestedScore: 88,
  PronAccuracy: 86,
  PronFluency: 84,
  PronCompletion: 100,
  Words: [],
};

function mockFetch(body: unknown): jest.Mock {
  const fetchMock = jest.fn().mockResolvedValue({
    status: 200,
    ok: true,
    text: async () => JSON.stringify(body),
  });
  globalThis.fetch = fetchMock as unknown as typeof fetch;
  return fetchMock;
}

describe('parseReadingResult', () => {
  it('上报参考句与原始结果，返回服务器解析的分数、错词与多读处数', async () => {
    const fetchMock = mockFetch({
      code: '200',
      data: {
        score: 88,
        extraCount: 2,
        errorWords: [{ word: 'apples', type: 'MISREAD' }],
      },
    });

    await expect(parseReadingResult('I like apples', RAW_RESULT)).resolves.toEqual({
      score: 88,
      extraCount: 2,
      errorWords: [{ word: 'apples', type: 'MISREAD' }],
    });

    const [url, init] = fetchMock.mock.calls[0];
    expect(String(url)).toContain('/api/v1/speech/results');
    expect(init.method).toBe('POST');
    expect(JSON.parse(init.body)).toEqual({
      referenceText: 'I like apples',
      result: RAW_RESULT,
    });
  });
});

describe('speechAttemptErrorMessage', () => {
  it('主动取消不提示，由页面丢弃本次结果', () => {
    expect(speechAttemptErrorMessage(new SpeechError('canceled', '取消'))).toBeNull();
    expect(speechAttemptErrorMessage({ code: 2005 })).toBeNull();
  });

  it('没听清、服务不可用与不支持分别给出固定文案', () => {
    expect(speechAttemptErrorMessage(new SpeechError('no-speech', '太短')))
      .toBe(SPEECH_NO_SPEECH_MESSAGE);
    expect(speechAttemptErrorMessage(new ApiError('18003', '没有匹配词')))
      .toBe(SPEECH_NO_SPEECH_MESSAGE);
    expect(speechAttemptErrorMessage(new ApiError('18002', '服务异常')))
      .toBe(SPEECH_UNAVAILABLE_MESSAGE);
    expect(speechAttemptErrorMessage(new SpeechError('unsupported', '缺模块')))
      .toBe(SPEECH_UNSUPPORTED_MESSAGE);
    expect(speechAttemptErrorMessage(new Error('网络失败')))
      .toBe(SPEECH_UNAVAILABLE_MESSAGE);
  });
});
