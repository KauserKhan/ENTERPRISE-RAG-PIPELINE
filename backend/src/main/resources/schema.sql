-- Enterprise RAG Pipeline Database Schema
-- PostgreSQL with pgvector extension

-- Enable pgvector extension (run as superuser if needed)
CREATE EXTENSION IF NOT EXISTS vector;

-- ============================================
-- DOCUMENTS TABLE
-- Stores original uploaded documents
-- ============================================
CREATE TABLE IF NOT EXISTS documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(500) NOT NULL,
    content TEXT,
    file_path VARCHAR(1000),
    file_type VARCHAR(100),
    file_size BIGINT,
    word_count INTEGER,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ingested_at TIMESTAMP,
    ingestion_status VARCHAR(50) DEFAULT 'PENDING',
    ingestion_error TEXT,
    metadata JSONB DEFAULT '{}',
    checksum VARCHAR(64),
    created_by VARCHAR(255),
    last_modified_by VARCHAR(255)
);

-- Indexes for documents table
CREATE INDEX IF NOT EXISTS idx_documents_title ON documents(title);
CREATE INDEX IF NOT EXISTS idx_documents_status ON documents(ingestion_status);
CREATE INDEX IF NOT EXISTS idx_documents_created_at ON documents(created_at);
CREATE INDEX IF NOT EXISTS idx_documents_file_type ON documents(file_type);
CREATE INDEX IF NOT EXISTS idx_documents_metadata ON documents USING GIN(metadata);

-- ============================================
-- DOCUMENT CHUNKS TABLE
-- Stores vectorized chunks of documents
-- ============================================
CREATE TABLE IF NOT EXISTS document_chunks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    chunk_text TEXT NOT NULL,
    chunk_index INTEGER NOT NULL,
    start_position INTEGER,
    end_position INTEGER,
    embedding VECTOR(1536),
    embedding_model VARCHAR(100),
    bm25_score FLOAT,
    combined_score FLOAT,
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    indexed_in_pinecone BOOLEAN DEFAULT FALSE,
    pinecone_id VARCHAR(255),
    UNIQUE(document_id, chunk_index)
);

-- Indexes for document_chunks table
CREATE INDEX IF NOT EXISTS idx_chunks_document_id ON document_chunks(document_id);
CREATE INDEX IF NOT EXISTS idx_chunks_pinecone ON document_chunks(pinecone_id) WHERE pinecone_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_chunks_indexed ON document_chunks(indexed_in_pinecone) WHERE indexed_in_pinecone = FALSE;

-- pgvector index for ANN search (IVF approximate nearest neighbor)
CREATE INDEX IF NOT EXISTS idx_chunks_embedding_cosine 
    ON document_chunks USING ivfflat (embedding vector_cosine_ops) 
    WITH (lists = 100);

-- ============================================
-- INGESTION_JOBS TABLE
-- Tracks async ingestion pipeline status
-- ============================================
CREATE TABLE IF NOT EXISTS ingestion_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    job_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) DEFAULT 'QUEUED',
    progress INTEGER DEFAULT 0,
    total_chunks INTEGER DEFAULT 0,
    processed_chunks INTEGER DEFAULT 0,
    error_message TEXT,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    metadata JSONB DEFAULT '{}'
);

CREATE INDEX IF NOT EXISTS idx_jobs_status ON ingestion_jobs(status);
CREATE INDEX IF NOT EXISTS idx_jobs_document_id ON ingestion_jobs(document_id);

-- ============================================
-- QUERY_LOGS TABLE
-- Analytics for RAG queries
-- ============================================
CREATE TABLE IF NOT EXISTS query_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    query_text TEXT NOT NULL,
    response_text TEXT,
    sources JSONB,
    model_used VARCHAR(100),
    latency_ms INTEGER,
    search_method VARCHAR(50),
    top_k_results INTEGER,
    reranking_applied BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    user_id VARCHAR(255),
    session_id VARCHAR(255),
    metadata JSONB DEFAULT '{}'
);

CREATE INDEX IF NOT EXISTS idx_query_logs_created ON query_logs(created_at);
CREATE INDEX IF NOT EXISTS idx_query_logs_session ON query_logs(session_id);

-- ============================================
-- BENCHMARK_RESULTS TABLE
-- Stores benchmark metrics
-- ============================================
CREATE TABLE IF NOT EXISTS benchmark_results (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    benchmark_name VARCHAR(100) NOT NULL,
    vector_count INTEGER NOT NULL,
    query_count INTEGER NOT NULL,
    avg_latency_ms FLOAT,
    p50_latency_ms FLOAT,
    p95_latency_ms FLOAT,
    p99_latency_ms FLOAT,
    recall_at_10 FLOAT,
    mrr FLOAT,
    ndcg FLOAT,
    storage_mb FLOAT,
    index_size_mb FLOAT,
    config JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_benchmark_name ON benchmark_results(benchmark_name);
CREATE INDEX IF NOT EXISTS idx_benchmark_created ON benchmark_results(created_at);

-- ============================================
-- VECTOR_STORES TABLE
-- Track vector storage sync status
-- ============================================
CREATE TABLE IF NOT EXISTS vector_stores (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    store_type VARCHAR(50) NOT NULL,
    store_name VARCHAR(100) NOT NULL,
    total_vectors INTEGER DEFAULT 0,
    last_sync_at TIMESTAMP,
    sync_status VARCHAR(50),
    config JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- FUNCTIONS AND TRIGGERS
-- ============================================

-- Function to update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Trigger for documents table
DROP TRIGGER IF EXISTS update_documents_updated_at ON documents;
CREATE TRIGGER update_documents_updated_at
    BEFORE UPDATE ON documents
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- Trigger for vector_stores table
DROP TRIGGER IF EXISTS update_vector_stores_updated_at ON vector_stores;
CREATE TRIGGER update_vector_stores_updated_at
    BEFORE UPDATE ON vector_stores
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- ============================================
-- VIEWS
-- ============================================

-- Document status overview
CREATE OR REPLACE VIEW document_status_overview AS
SELECT 
    ingestion_status,
    COUNT(*) as count,
    AVG(word_count) as avg_words
FROM documents
GROUP BY ingestion_status;

-- Chunk statistics per document
CREATE OR REPLACE VIEW chunk_statistics AS
SELECT 
    d.id,
    d.title,
    COUNT(c.id) as chunk_count,
    AVG(LENGTH(c.chunk_text)) as avg_chunk_length,
    COUNT(c.embedding) as embedded_count
FROM documents d
LEFT JOIN document_chunks c ON d.id = c.document_id
GROUP BY d.id, d.title;

-- ============================================
-- INITIAL DATA
-- ============================================

-- Insert default vector stores
INSERT INTO vector_stores (store_type, store_name, config)
VALUES 
    ('postgresql', 'local-pgvector', '{"dimension": 1536, "metric": "cosine"}'),
    ('pinecone', 'cloud-index', '{"dimension": 1536, "metric": "cosine", "cloud": "aws", "region": "us-east-1"}')
ON CONFLICT DO NOTHING;

-- Grant permissions (adjust as needed for your setup)
-- GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO your_app_user;
-- GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO your_app_user;