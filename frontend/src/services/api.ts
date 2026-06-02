import axios from 'axios';

const API_BASE_URL = '/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor
api.interceptors.request.use(
  (config) => {
    console.log(`API Request: ${config.method?.toUpperCase()} ${config.url}`);
    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor
api.interceptors.response.use(
  (response) => response,
  (error) => {
    console.error('API Error:', error.response?.data || error.message);
    return Promise.reject(error);
  }
);

// Document APIs
export const documentApi = {
  upload: async (file: File, createdBy: string = 'system') => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('createdBy', createdBy);
    
    const response = await api.post('/documents/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return response.data;
  },
  
  getAll: async (page: number = 0, size: number = 20) => {
    const response = await api.get(`/documents?page=${page}&size=${size}`);
    return response.data;
  },
  
  getById: async (id: string) => {
    const response = await api.get(`/documents/${id}`);
    return response.data;
  },
  
  getChunks: async (id: string) => {
    const response = await api.get(`/documents/${id}/chunks`);
    return response.data;
  },
  
  getStatus: async (id: string) => {
    const response = await api.get(`/documents/${id}/status`);
    return response.data;
  },
  
  delete: async (id: string) => {
    const response = await api.delete(`/documents/${id}`);
    return response.data;
  },
  
  search: async (keyword: string, page: number = 0, size: number = 20) => {
    const response = await api.get(`/documents/search?keyword=${keyword}&page=${page}&size=${size}`);
    return response.data;
  },
};

// RAG APIs
export const ragApi = {
  query: async (query: string, options?: {
    sessionId?: string;
    topK?: number;
    vectorWeight?: number;
    bm25Weight?: number;
    enableReranking?: boolean;
  }) => {
    const response = await api.post('/rag/query', {
      query,
      ...options,
    });
    return response.data;
  },
  
  chat: async (question: string, context: string = '', sessionId: string = 'default') => {
    const response = await api.post('/rag/chat', {
      question,
      context,
      sessionId,
    });
    return response.data;
  },
  
  getHistory: async (sessionId: string, limit: number = 20) => {
    const response = await api.get(`/rag/history/${sessionId}?limit=${limit}`);
    return response.data;
  },
  
  getStats: async () => {
    const response = await api.get('/rag/stats');
    return response.data;
  },
};

// Sync APIs
export const syncApi = {
  syncToPinecone: async (batchSize: number = 100) => {
    const response = await api.post(`/sync/pinecone?batchSize=${batchSize}`);
    return response.data;
  },
  
  syncDocument: async (documentId: string) => {
    const response = await api.post(`/sync/pinecone/${documentId}`);
    return response.data;
  },
  
  getStatus: async () => {
    const response = await api.get('/sync/status');
    return response.data;
  },
  
  deleteFromPinecone: async (documentId: string) => {
    const response = await api.delete(`/sync/pinecone/${documentId}`);
    return response.data;
  },
};

// Stats APIs
export const statsApi = {
  getStats: async () => {
    const response = await api.get('/stats');
    return response.data;
  },
  
  getHealth: async () => {
    const response = await api.get('/stats/health');
    return response.data;
  },
};

// Benchmark APIs
export const benchmarkApi = {
  run: async (type: string = 'comparison', vectorCount: number = 1000) => {
    const response = await api.post(`/benchmark/run?type=${type}&vectorCount=${vectorCount}`);
    return response.data;
  },
  
  runSync: async (type: string = 'comparison', vectorCount: number = 1000) => {
    const response = await api.post(`/benchmark/run-sync?type=${type}&vectorCount=${vectorCount}`);
    return response.data;
  },
  
  getResults: async () => {
    const response = await api.get('/benchmark/results');
    return response.data;
  },
  
  quickBenchmark: async (vectors: number = 100) => {
    const response = await api.post(`/benchmark/quick?vectors=${vectors}`);
    return response.data;
  },
};

export default api;