package com.example.photowatermark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.photowatermark.data.AndroidAddressRepository
import com.example.photowatermark.data.AndroidPhotoRepository
import com.example.photowatermark.data.AndroidTextHistoryRepository
import com.example.photowatermark.domain.ProcessWatermarkPhotoUseCase
import com.example.photowatermark.presentation.WatermarkViewModel
import com.example.photowatermark.ui.WatermarkScreen
import com.example.photowatermark.ui.theme.LightBluePhotoWatermarkTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WatermarkViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val addressRepository = AndroidAddressRepository(applicationContext)
                val photoRepository = AndroidPhotoRepository(applicationContext)
                val textHistoryRepository = AndroidTextHistoryRepository(applicationContext)
                val processWatermarkPhotoUseCase = ProcessWatermarkPhotoUseCase(
                    addressRepository = addressRepository,
                    photoRepository = photoRepository,
                    textHistoryRepository = textHistoryRepository
                )
                return WatermarkViewModel(
                    processWatermarkPhotoUseCase = processWatermarkPhotoUseCase,
                    textHistoryRepository = textHistoryRepository
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LightBluePhotoWatermarkTheme {
                WatermarkScreen(viewModel = viewModel)
            }
        }
    }
}
