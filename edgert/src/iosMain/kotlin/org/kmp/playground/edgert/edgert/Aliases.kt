package org.kmp.playground.edgert.edgert

import org.kmp.playground.edgert.delegation.*
import org.kmp.playground.edgert.interpreter.*
import org.kmp.playground.edgert.edgert.*
import org.kmp.playground.edgert.model.*
import org.kmp.playground.edgert.tensor.*

import cocoapods.TFLTensorFlowLite.TFLTensor
import cocoapods.TFLTensorFlowLite.TFLInterpreter
import cocoapods.TFLTensorFlowLite.TFLInterpreterOptions

import swiftPMImport.io.github.shadadman.edgert.ExecuTorchModule
import swiftPMImport.io.github.shadadman.edgert.ExecuTorchValue
import swiftPMImport.io.github.shadadman.edgert.ExecuTorchTensor
import swiftPMImport.io.github.shadadman.edgert.ExecuTorchDataType
import swiftPMImport.io.github.shadadman.edgert.ExecuTorchSizeOfDataType
import swiftPMImport.io.github.shadadman.edgert.create
import platform.Foundation.NSData

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
internal typealias PlatformInterpreter = TFLInterpreter
@OptIn(ExperimentalForeignApi::class)
internal typealias PlatformTensor = TFLTensor
@OptIn(ExperimentalForeignApi::class)
internal typealias PlatformInterpreterOptions = TFLInterpreterOptions

@OptIn(ExperimentalForeignApi::class)
internal typealias PlatformPytorchModule = ExecuTorchModule
@OptIn(ExperimentalForeignApi::class)
internal typealias PlatformPytorchEValue = ExecuTorchValue
@OptIn(ExperimentalForeignApi::class)
internal typealias PlatformPytorchTensor = ExecuTorchTensor
@OptIn(ExperimentalForeignApi::class)
internal typealias PlatformPytorchDataType = ExecuTorchDataType
@OptIn(ExperimentalForeignApi::class)
internal fun platformPytorchSizeOfDataType(dataType: ExecuTorchDataType): Long =
    ExecuTorchSizeOfDataType(dataType)
@OptIn(ExperimentalForeignApi::class)
internal fun createPlatformPytorchTensor(
    data: NSData,
    shape: List<*>,
    dataType: ExecuTorchDataType
): ExecuTorchTensor = ExecuTorchTensor.create(data = data, shape = shape, dataType = dataType)








