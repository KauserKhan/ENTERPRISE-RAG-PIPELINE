import { create } from 'zustand';

interface AppState {
  documents: any[];
  totalDocuments: number;
  currentPage: number;
  isLoading: boolean;
  error: string | null;
  
  // Stats
  stats: any | null;
  
  // Chat
  messages: { role: 'user' | 'assistant'; content: string }[];
  sessionId: string;
  
  // Actions
  setDocuments: (docs: any[]) => void;
  setTotalDocuments: (total: number) => void;
  setCurrentPage: (page: number) => void;
  setLoading: (loading: boolean) => void;
  setError: (error: string | null) => void;
  setStats: (stats: any) => void;
  addMessage: (role: 'user' | 'assistant', content: string) => void;
  clearMessages: () => void;
  setSessionId: (sessionId: string) => void;
}

export const useAppStore = create<AppState>((set) => ({
  documents: [],
  totalDocuments: 0,
  currentPage: 0,
  isLoading: false,
  error: null,
  stats: null,
  messages: [],
  sessionId: crypto.randomUUID(),
  
  setDocuments: (documents) => set({ documents }),
  setTotalDocuments: (totalDocuments) => set({ totalDocuments }),
  setCurrentPage: (currentPage) => set({ currentPage }),
  setLoading: (isLoading) => set({ isLoading }),
  setError: (error) => set({ error }),
  setStats: (stats) => set({ stats }),
  
  addMessage: (role, content) => set((state) => ({
    messages: [...state.messages, { role, content }],
  })),
  
  clearMessages: () => set({ messages: [] }),
  setSessionId: (sessionId) => set({ sessionId }),
}));