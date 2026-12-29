package com.capstonebangkit.voishy.data

import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Scorer
import com.capstonebangkit.voishy.scoring.Trouble
import javax.inject.Inject

/** Until the app can talk to the server, there is none. */
class NoServer @Inject constructor(private val database: VoishyDatabase) :
    ArticleSource,
    ReportSource,
    Scorer {
    private val nothing = Loaded.Not(Trouble.NO_SERVER)

    override suspend fun all() = nothing
    override suspend fun themes(region: Region) = all()
    override suspend fun one(id: Int) = nothing
    override suspend fun remember(from: SentenceRef?, scored: Attempt.Scored) = Unit
    override suspend fun report() = nothing

    override suspend fun check(text: String) = Attempt.Failed(Trouble.NO_SERVER)
    override suspend fun score(samples: ShortArray, text: String, from: SentenceRef?) = check(text)

    override suspend fun erase(): Trouble? {
        database.practice().erase()
        return null
    }
}
