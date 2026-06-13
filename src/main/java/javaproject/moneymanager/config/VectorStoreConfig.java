package javaproject.moneymanager.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.redis.RedisVectorStore;
import org.springframework.ai.vectorstore.redis.RedisVectorStore.MetadataField;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import redis.clients.jedis.JedisPooled;

/**
 * Supplies the {@link VectorStore} used by the RAG chat. It is swappable via the
 * {@code app.vectorstore.type} property:
 *
 * <ul>
 *   <li>{@code memory} (default) — an in-memory {@link SimpleVectorStore}. No Redis needed,
 *       so the app boots and the whole site works locally. The store is a singleton, so
 *       indexed transactions persist for the lifetime of the running app (but not across
 *       restarts, and not shared across multiple instances).</li>
 *   <li>{@code redis} — a persistent {@link RedisVectorStore}. Used in Docker/Kubernetes.</li>
 * </ul>
 *
 * <p>We define the bean ourselves (rather than using Spring AI's auto-configured Redis store)
 * so we can declare {@code profileId} as a filterable tag — that is what lets a user's chat
 * retrieve only their own transactions (see AiRagChatService). Spring AI's auto-config is
 * {@code @ConditionalOnMissingBean(VectorStore.class)}, so once we provide a VectorStore of
 * any bean name, the framework's default backs off.
 */
@Configuration
public class VectorStoreConfig {

  /** Metadata key stamped on every transaction document and filtered on at query time. */
  public static final String PROFILE_ID_FIELD = "profileId";

  // --- In-memory fallback (default): no Redis required ---
  @Bean
  @ConditionalOnProperty(name = "app.vectorstore.type", havingValue = "memory", matchIfMissing = true)
  public VectorStore simpleVectorStore(EmbeddingModel embeddingModel) {
    return SimpleVectorStore.builder(embeddingModel).build();
  }

  // --- Persistent Redis store: active only when app.vectorstore.type=redis ---
  @Bean
  @ConditionalOnProperty(name = "app.vectorstore.type", havingValue = "redis")
  public JedisPooled jedisPooled(
      @Value("${spring.data.redis.host}") String host,
      @Value("${spring.data.redis.port}") int port) {
    return new JedisPooled(host, port);
  }

  @Bean
  @ConditionalOnProperty(name = "app.vectorstore.type", havingValue = "redis")
  public VectorStore redisVectorStore(
      JedisPooled jedisPooled,
      EmbeddingModel embeddingModel,
      @Value("${spring.ai.vectorstore.redis.index-name}") String indexName,
      @Value("${spring.ai.vectorstore.redis.prefix}") String prefix,
      @Value("${spring.ai.vectorstore.redis.initialize-schema:true}") boolean initializeSchema) {
    return RedisVectorStore.builder(jedisPooled, embeddingModel)
        .indexName(indexName)
        .prefix(prefix)
        // Declared so RediSearch indexes it as a TAG we can filter on by user.
        .metadataFields(MetadataField.tag(PROFILE_ID_FIELD))
        .initializeSchema(initializeSchema)
        .build();
  }
}
