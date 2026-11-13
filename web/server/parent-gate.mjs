// A single PIN prompt serves concurrent actions; cancellation releases every waiter.
export function createParentGate(request) {
  let pending;
  return function unlock() {
    if (pending) return pending;
    let resolve, reject;
    const promise = new Promise((yes, no) => { resolve = yes; reject = no; });
    pending = promise.finally(() => { pending = undefined; });
    try { request({ resolve, reject }); } catch (error) { reject(error); }
    return pending;
  };
}
