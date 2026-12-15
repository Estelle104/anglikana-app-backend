package com.anglikana.backoffice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * Pool de threads des imports généralisés. Un thread exécute le job (un seul import actif à la
 * fois) ; les autres contrôlent les valeurs des fichiers en parallèle, un fichier par tâche.
 *
 * <p>4 threads, file de 20 tâches (11 fichiers au plus par import) ; au-delà, la tâche s'exécute dans
 * le thread qui la soumet ({@code CallerRunsPolicy}) plutôt que d'être refusée. À l'arrêt, les tâches
 * en cours ont 30 secondes pour finir ; un job interrompu est marqué en échec au redémarrage.</p>
 *
 * <p>Déclarer ce bean {@code Executor} retire l'exécuteur par défaut de Spring Boot
 * ({@code applicationTaskExecutor}), que l'application n'utilise pas.</p>
 */
@Configuration
public class ImportAsyncConfig {

    public static final String EXECUTEUR_IMPORT = "importExecutor";

    @Bean(name = EXECUTEUR_IMPORT)
    public ThreadPoolTaskExecutor importExecutor() {
        ThreadPoolTaskExecutor executeur = new ThreadPoolTaskExecutor();
        executeur.setCorePoolSize(4);
        executeur.setMaxPoolSize(4);
        executeur.setQueueCapacity(20);
        executeur.setThreadNamePrefix("import-");
        executeur.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executeur.setWaitForTasksToCompleteOnShutdown(true);
        executeur.setAwaitTerminationSeconds(30);
        return executeur;
    }
}
