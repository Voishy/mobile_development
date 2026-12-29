package com.capstonebangkit.voishy.di

import com.capstonebangkit.voishy.recording.Microphone
import com.capstonebangkit.voishy.recording.Player
import com.capstonebangkit.voishy.recording.Recorder
import com.capstonebangkit.voishy.recording.Speaker
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface VoiceModule {
    @Binds
    fun recorder(microphone: Microphone): Recorder

    @Binds
    fun player(speaker: Speaker): Player
}
