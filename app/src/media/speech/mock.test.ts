import { buildMockResult, splitReferenceWords } from './mock';

describe('splitReferenceWords', () => {
  it('按空白切分并去掉空项', () => {
    expect(splitReferenceWords('  I  like   apples ')).toEqual(['I', 'like', 'apples']);
    expect(splitReferenceWords('   ')).toEqual([]);
  });
});

describe('buildMockResult', () => {
  it('个人跟读固定 88 分，参考词不少于 3 个时最长词读错', () => {
    const result = buildMockResult('I like apples', 1200, 'reading');

    expect(result.SuggestedScore).toBe(88);
    expect(result.PronAccuracy).toBe(88);
    expect(result.PronFluency).toBe(88);
    expect(result.PronCompletion).toBe(100);
    expect(result.Words).toHaveLength(3);
    expect(result.Words.map((word) => word.ReferenceWord)).toEqual([
      'I_1',
      'like_2',
      'apples_3',
    ]);
    expect(result.Words.every((word) => word.MatchTag === 0)).toBe(true);

    const wrong = result.Words.filter((word) => word.PronAccuracy < 60);
    expect(wrong).toHaveLength(1);
    expect(wrong[0].Word).toBe('apples');
    expect(wrong[0].PronAccuracy).toBe(50);
    expect(result.Words.filter((word) => word.Word !== 'apples')
      .every((word) => word.PronAccuracy === 88)).toBe(true);
  });

  it('个人跟读少于 3 个参考词时全部读对', () => {
    const result = buildMockResult('hello world', 1200, 'reading');

    expect(result.SuggestedScore).toBe(88);
    expect(result.Words.every((word) => word.PronAccuracy === 88)).toBe(true);
  });

  it('作业不足 2.5 秒全部读对', () => {
    const result = buildMockResult('I like apples', 2499, 'homework');

    expect(result.Words.every((word) => word.PronAccuracy === 88)).toBe(true);
  });

  it('作业达到 2.5 秒时最长词读错', () => {
    const result = buildMockResult('I like apples', 2500, 'homework');

    expect(result.Words.find((word) => word.Word === 'apples')?.PronAccuracy).toBe(50);
    expect(result.Words.filter((word) => word.PronAccuracy < 60)).toHaveLength(1);
  });

  it('等长最长词取第一个', () => {
    const result = buildMockResult('aa bb cc', 3000, 'homework');

    expect(result.Words[0].PronAccuracy).toBe(50);
    expect(result.Words[1].PronAccuracy).toBe(88);
    expect(result.Words[2].PronAccuracy).toBe(88);
  });

  it('空参考文本返回空词表', () => {
    const result = buildMockResult('   ', 3000, 'reading');

    expect(result.Words).toEqual([]);
    expect(result.SuggestedScore).toBe(88);
  });
});
