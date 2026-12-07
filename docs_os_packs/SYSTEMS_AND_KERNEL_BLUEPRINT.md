# Systems, Database Kernel & Lakehouse Architecture Reference (C++20 / Linux / Storage)
## 1. Execution & Storage Engine Core
- Vectorized execution pipelines operating over columnar batches (Apache Arrow memory layout, cache-line aligned 64-byte buffers, SIMD filtering & late materialization).
- Storage formats: Apache Parquet (row groups, column chunks, dictionary + RLE/BitPacking + ZSTD/LZ4 compression, page indexes) and Apache Iceberg (snapshot isolation, manifest lists, manifest files, partition evolution, hidden partitioning).
- Query IR & Parsing: Substrait cross-language relational algebra plans; thin C/C++ boundaries (`libpg_query` for SQL AST, `simdjson` for high-throughput JSON ingestion, `CRoaring` for compressed bitmap indexes, `liburing` for asynchronous Linux io_uring zero-copy disk I/O).

## 2. Concurrency, Memory & Durability
- MVCC (Multi-Version Concurrency Control) with epoch-based reclamation / hazard pointers for lock-free reads.
- Write-Ahead Logging (WAL) with CRC32C checksums, group commit batching, and deterministic crash recovery checkpoints.
- Buffer pool management: Clock-Pro / 2Q / LRU-K page eviction with pinned frame counters and NUMA-aware slab allocators.

## 3. Multi-Environment OS Control Matrix (0..100)
- NON_ROOT (Android Userland): Termux bridge (127.0.0.1:8765), scoped app storage (`power_os_20gb_ready`), Foreground Daemon Service, Intent/Voice/TTS hooks, offline/online 1B inference, BYO API pool.
- ROOT (Magisk / KernelSU / APatch): `su` capability probe, system-level telemetry, elevated shell automation hooks gated by explicit `0..100` user authority caps.
- PC (Linux / Windows / Workstation): LAN/Tailscale companion bridge (`pc ping`), large-scale dataset sharding (`shard plan`), and unified command syntax across mobile and desktop.
