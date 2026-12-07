type DraftOperation<T> = (store: IDBObjectStore) => IDBRequest<T>;

async function accessDraft<T>(mode: IDBTransactionMode, operation: DraftOperation<T>): Promise<T> {
  const database = await new Promise<IDBDatabase>((resolve, reject) => {
    const request = indexedDB.open('obra360-setup-drafts', 1);
    request.onupgradeneeded = () => request.result.createObjectStore('plans');
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
  try {
    return await new Promise<T>((resolve, reject) => {
      const transaction = database.transaction('plans', mode);
      const result = operation(transaction.objectStore('plans'));
      transaction.oncomplete = () => resolve(result.result);
      transaction.onabort = () => reject(transaction.error);
    });
  } finally {
    database.close();
  }
}

export function loadSetupPlan(key: string): Promise<File | undefined> {
  return accessDraft('readonly', (store) => store.get(key));
}

export async function saveSetupPlan(key: string, file?: File): Promise<void> {
  if (file) await accessDraft('readwrite', (store) => store.put(file, key));
  else await accessDraft('readwrite', (store) => store.delete(key));
}
