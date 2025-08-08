package io.github.pan3793

import org.apache.spark.sql.SparkSession

object Main {

  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().getOrCreate()
    println("SparkSession created")

    val nonDaemonThread = new Thread(() =>
      while (true) {
        println("Hello from non-daemon thread")
        Thread.sleep(3 * 1000L)
      }
    )
    nonDaemonThread.setName("SPARK-53198-non-daemon")
    nonDaemonThread.setDaemon(false)
    nonDaemonThread.start()

    println("Waiting 10s")
    Thread.sleep(10 * 1000L)

    spark.stop()
    println("SparkSession stopped")
  }
}
