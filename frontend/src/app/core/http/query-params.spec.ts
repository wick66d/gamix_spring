import { queryParams } from './query-params';

describe('queryParams', () => {
  it('leaves out what is not set, but keeps 0 and false', () => {
    const params = queryParams({ page: 0, last: false, search: '', sort: undefined, size: null });
    expect(params.toString()).toBe('page=0&last=false');
  });

  it('repeats the parameter for a list, which Spring reads as List<Long>', () => {
    expect(queryParams({ regions: [1, 2], platforms: [] }).toString()).toBe('regions=1&regions=2');
  });
});
