import { bytesToBase64 } from './base64';

describe('bytesToBase64', () => {
  it('编码空数组与不足三字节的尾部', () => {
    expect(bytesToBase64(new Uint8Array([]))).toBe('');
    expect(bytesToBase64(new Uint8Array([77]))).toBe('TQ==');
    expect(bytesToBase64(new Uint8Array([77, 97]))).toBe('TWE=');
    expect(bytesToBase64(new Uint8Array([77, 97, 110]))).toBe('TWFu');
  });

  it('跨多个三元组时结果正确', () => {
    const bytes = new Uint8Array([0, 0, 0, 1, 2, 3, 4]);
    expect(bytesToBase64(bytes)).toBe('AAAAAQIDBA==');
  });
});
