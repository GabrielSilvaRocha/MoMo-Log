package br.com.mo2log.mobile.sync

import android.annotation.TargetApi
import android.content.Context
import android.content.pm.PackageManager
import android.health.connect.AggregateRecordsRequest
import android.health.connect.AggregateRecordsResponse
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.ReadRecordsRequestUsingFilters
import android.health.connect.ReadRecordsResponse
import android.health.connect.TimeInstantRangeFilter
import android.health.connect.datatypes.AggregationType
import android.health.connect.datatypes.DataOrigin
import android.health.connect.datatypes.DistanceRecord
import android.health.connect.datatypes.ExerciseSessionRecord
import android.health.connect.datatypes.ExerciseSessionType
import android.health.connect.datatypes.Record
import android.os.Build
import android.os.OutcomeReceiver
import br.com.mo2log.mobile.Mo2HealthRun
import br.com.mo2log.mobile.Mo2RunImport
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/** O que da para saber em qualquer versao do Android, sem carregar as classes do Conexao Saude. */
object Mo2HealthAccess {
    const val ReadExercise = "android.permission.health.READ_EXERCISE"
    const val ReadDistance = "android.permission.health.READ_DISTANCE"
    val permissions = arrayOf(ReadExercise, ReadDistance)

    /** O Conexao Saude faz parte do sistema a partir do Android 14. */
    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    fun granted(context: Context): Boolean =
        supported && permissions.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
}

/** Le corridas do Conexao Saude. Somente leitura: o app nao grava nada la. */
@TargetApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class Mo2HealthConnect(private val context: Context) {

    /** Bloqueia ate terminar; chamar fora da thread principal. */
    fun recentRuns(now: Instant = Instant.now()): List<Mo2HealthRun> {
        val manager = context.getSystemService(HealthConnectManager::class.java)
            ?: throw IllegalStateException("Conexão Saúde indisponível")
        val sessions = read(manager, ExerciseSessionRecord::class.java, now.minus(HISTORY), now)
        return sessions.filter { it.exerciseType in runningTypes }.map { session -> run(manager, session) }
    }

    private fun run(manager: HealthConnectManager, session: ExerciseSessionRecord): Mo2HealthRun {
        val origin = session.metadata.dataOrigin
        val meters = aggregate(manager, DistanceRecord.DISTANCE_TOTAL, session, origin)?.inMeters?.takeIf { it > 0.0 }
            // O total so considera apps na lista de prioridade do Conexao Saude; os registros valem para todos.
            ?: read(manager, DistanceRecord::class.java, session.startTime, session.endTime, origin).sumOf { it.distance.inMeters }
        // O total de exercicio desconta as pausas que o outro app informou.
        val activeMs = aggregate(manager, ExerciseSessionRecord.EXERCISE_DURATION_TOTAL, session, origin)?.takeIf { it > 0L }
            ?: Duration.between(session.startTime, session.endTime).toMillis()
        return Mo2HealthRun(
            id = session.metadata.id,
            origin = origin.packageName.orEmpty(),
            title = session.title?.toString()?.trim().orEmpty(),
            startMs = session.startTime.toEpochMilli(),
            endMs = session.endTime.toEpochMilli(),
            day = Mo2RunImport.localDay(session.startTime, session.startZoneOffset),
            time = Mo2RunImport.localTime(session.startTime, session.startZoneOffset),
            distanceKm = meters / 1000.0,
            durationSeconds = activeMs / 1000L,
        )
    }

    /** Uma pagina traz ate mil registros, bem mais do que 30 dias de exercicios. */
    private fun <T : Record> read(
        manager: HealthConnectManager,
        type: Class<T>,
        start: Instant,
        end: Instant,
        origin: DataOrigin? = null,
    ): List<T> {
        val request = ReadRecordsRequestUsingFilters.Builder(type).setTimeRangeFilter(range(start, end))
        if (origin != null) request.addDataOrigins(origin)
        return await<ReadRecordsResponse<T>> { executor, receiver -> manager.readRecords(request.build(), executor, receiver) }.records
    }

    private fun <T : Any> aggregate(
        manager: HealthConnectManager,
        type: AggregationType<T>,
        session: ExerciseSessionRecord,
        origin: DataOrigin,
    ): T? {
        val request = AggregateRecordsRequest.Builder<T>(range(session.startTime, session.endTime))
            .addAggregationType(type)
            .addDataOriginsFilter(origin)
            .build()
        return await<AggregateRecordsResponse<T>> { executor, receiver -> manager.aggregate(request, executor, receiver) }.get(type)
    }

    private fun range(start: Instant, end: Instant) =
        TimeInstantRangeFilter.Builder().setStartTime(start).setEndTime(end).build()

    private fun <T : Any> await(call: (Executor, OutcomeReceiver<T, HealthConnectException>) -> Unit): T {
        val future = CompletableFuture<T>()
        call(Executor { it.run() }, object : OutcomeReceiver<T, HealthConnectException> {
            override fun onResult(result: T) {
                future.complete(result)
            }

            override fun onError(error: HealthConnectException) {
                future.completeExceptionally(error)
            }
        })
        return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    private companion object {
        /** Sem outra permissao, o Android so libera os 30 dias anteriores a conexao. */
        val HISTORY: Duration = Duration.ofDays(30)
        const val TIMEOUT_SECONDS = 20L
        val runningTypes = setOf(
            ExerciseSessionType.EXERCISE_SESSION_TYPE_RUNNING,
            ExerciseSessionType.EXERCISE_SESSION_TYPE_RUNNING_TREADMILL,
        )
    }
}
