import { reportHomeworkSpeechResult } from './studentHomeworks';

const RAW_RESULT = {
  SuggestedScore: 88,
  PronAccuracy: 86,
  PronFluency: 84,
  PronCompletion: 100,
  Words: [
    { Word: 'Hello', ReferenceWord: 'Hello_1', PronAccuracy: 88, PronFluency: 88, MatchTag: 0 },
  ],
};

const SENTENCE = {
  seq: 1,
  text: 'Hello',
  words: [{ word: 'Hello', status: 'CORRECT' }],
  problemWords: [],
  bestWords: [{ word: 'Hello', status: 'CORRECT' }],
  bestProblemWords: [],
  bestProblemCount: 0,
  attempts: 1,
};

const TASK = {
  taskType: 2,
  status: 1,
  submittedVersion: null,
  submittedAt: null,
  attemptedSentences: 1,
  totalSentences: 3,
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

describe('reportHomeworkSpeechResult', () => {
  it('按契约上报 taskType、快照 id、seq 与端侧原始结果', async () => {
    const fetchMock = mockFetch({
      code: '200',
      data: { sentence: SENTENCE, task: TASK },
    });

    await expect(reportHomeworkSpeechResult('9001', {
      taskType: 3,
      lessonSnapshotId: '8001',
      seq: 2,
      result: RAW_RESULT,
    })).resolves.toEqual({ sentence: SENTENCE, task: TASK });

    const [url, init] = fetchMock.mock.calls[0];
    expect(String(url)).toContain('/api/v1/homeworks/9001/speech-results');
    expect(init.method).toBe('POST');
    expect(JSON.parse(init.body)).toEqual({
      taskType: 3,
      lessonSnapshotId: '8001',
      seq: 2,
      result: RAW_RESULT,
    });
  });

  it('服务器返回 18003 时抛出业务错误，页面据此不计次数', async () => {
    mockFetch({ code: '18003', message: '没听清，请再试一次' });

    await expect(reportHomeworkSpeechResult('9001', {
      taskType: 2,
      lessonSnapshotId: '8001',
      seq: 1,
      result: RAW_RESULT,
    })).rejects.toMatchObject({ code: '18003' });
  });
});
