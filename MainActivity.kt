package com.xiaomi.sound.hyperos

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.chip.ChipGroup
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private var bluetoothAdapter: BluetoothAdapter? = null
    private lateinit var tvStatus: TextView
    private lateinit var tvVolumeVal: TextView

    // 澎湃OS (Android 12+) 动态蓝牙权限请求器
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            initBluetoothConnection()
        } else {
            tvStatus.text = "状态：缺少蓝牙/附近设备权限，请在澎湃OS设置中开启"
            Toast.makeText(this, "需要权限以连接小米音响", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tv_device_status)
        tvVolumeVal = findViewById(R.id.tv_woofer_vol_val)
        val seekBarWoofer = findViewById<SeekBar>(R.id.seekbar_woofer)
        val chipGroupEq = findViewById<ChipGroup>(R.id.chip_group_eq)
        val btnReconnect = findViewById<MaterialButton>(R.id.btn_reconnect)

        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter

        // 低音炮音量调节监听
        seekBarWoofer.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvVolumeVal.text = "低音炮音量：$progress%"
                // TODO: 在此处通过 GATT/RFCOMM 通道发送音量指令
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 音效风格切换 (标准/电影/电视/流行/摇滚/古典/爵士/自定义)
        chipGroupEq.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val eqName = when (checkedIds[0]) {
                    R.id.chip_standard -> "标准"
                    R.id.chip_movie -> "电影"
                    R.id.chip_tv -> "电视"
                    R.id.chip_pop -> "流行"
                    R.id.chip_rock -> "摇滚"
                    else -> "自定义"
                }
                Toast.makeText(this, "已切换至「$eqName」音效", Toast.LENGTH_SHORT).show()
            }
        }

        btnReconnect.setOnClickListener {
            checkAndRequestPermissions()
        }

        // 启动时自动检查权限
        checkAndRequestPermissions()
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_SCAN)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            initBluetoothConnection()
        }
    }

    private fun initBluetoothConnection() {
        if (bluetoothAdapter == null || !bluetoothAdapter!!.isEnabled) {
            tvStatus.text = "状态：请先开启手机蓝牙"
            return
        }
        tvStatus.text = "状态：已就绪，正在搜索小米音响设备... (v1.2.6)"
        // 旧版协议兼容：在此处启动 SoundbarService 进行设备配对与通信
    }
}