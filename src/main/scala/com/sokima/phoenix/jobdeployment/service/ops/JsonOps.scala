package com.sokima.phoenix.jobdeployment.service.ops

import io.circe.Json

trait JsonOps {

  protected def mergeJson(existing: Option[Json], patch: Option[Json]): Option[Json] =
    patch match {
      case Some(patchJson) => Some(existing.fold(patchJson)(deepMerge(_, patchJson)))
      case None            => existing
    }

  protected def deepMerge(existing: Json, patch: Json): Json =
    (existing.asObject, patch.asObject) match {
      case (Some(existingObject), Some(patchObject)) =>
        Json.fromJsonObject(
          patchObject.toIterable.foldLeft(existingObject) { case (acc, (key, patchValue)) =>
            val nextValue = acc(key).fold(patchValue)(deepMerge(_, patchValue))
            acc.add(key, nextValue)
          }
        )
      case _ => patch
    }
}
