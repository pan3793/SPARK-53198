## Background

This is simple project to verify SPARK-53198.

In local / K8s cluster mode, unlike YARN, the non-daemon thread blocks the driver JVM exit
even if `SparkContext` is stopped. This is a challenge for user to migrate their Spark workloads
from YARN to K8s, especially when non-daemon threads are created by third-party libraries.

## Test

To verify the patch, build this project and submit it to Spark.

```shell
./mvnw clean package
```

When submit to Spark 4.0.0 in local mode
```shell
spark-4.0.0-bin-hadoop3/bin/spark-submit \
  --master local \
  --class io.github.pan3793.Main \
  ~/Projects/SPARK-53198/target/SPARK-53198-1.0.jar
```

Driver JVM will not exit even after SparkContext is stopped.
```
...
SparkSession created
Waiting 10s
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
25/08/08 21:57:28 INFO SparkContext: SparkContext is stopping with exitCode 0 from stop at Main.scala:24.
25/08/08 21:57:28 INFO SparkUI: Stopped Spark web UI at http://192.168.8.186:4040
25/08/08 21:57:28 INFO MapOutputTrackerMasterEndpoint: MapOutputTrackerMasterEndpoint stopped!
25/08/08 21:57:28 INFO MemoryStore: MemoryStore started with capacity 2.2 GiB
25/08/08 21:57:28 INFO MemoryStore: MemoryStore cleared
25/08/08 21:57:28 INFO BlockManager: BlockManager stopped
25/08/08 21:57:28 INFO BlockManagerMaster: BlockManagerMaster stopped
25/08/08 21:57:28 INFO OutputCommitCoordinator$OutputCommitCoordinatorEndpoint: OutputCommitCoordinator stopped!
25/08/08 21:57:28 INFO SparkContext: Successfully stopped SparkContext
SparkSession stopped
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
<repeat forerver ...>
```

When submit to Spark with SPARK-53064 in local mode
```shell
spark-4.1.0-SNAPSHOT-bin-SPARK-53064/bin/spark-submit \
  --master local \
  --class io.github.pan3793.Main \
  --conf spark.plugins=org.apache.spark.deploy.SparkLivenessPlugin \
  --conf spark.driver.liveness.sparkContext.checkInterval=5s \
  --conf spark.driver.liveness.sparkContext.terminateDelay=30s \
  ~/Projects/SPARK-53198/target/SPARK-53198-1.0.jar
```

After SparkContext is stopped, Driver JVM exits after the configured delay duration.
```
...
SparkSession created
Waiting 10s
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
25/08/08 21:59:10 INFO SparkContext: SparkContext is stopping with exitCode 0 from stop at Main.scala:24.
25/08/08 21:59:10 INFO Server: Stopped Server@49580ca8{STOPPING}[11.0.25,sto=30000]
25/08/08 21:59:10 INFO Server: Shutdown Server@49580ca8{STOPPING}[11.0.25,sto=30000]
25/08/08 21:59:10 INFO AbstractConnector: Stopped Spark@1524a613{HTTP/1.1, (http/1.1)}{0.0.0.0:4040}
25/08/08 21:59:10 INFO SparkUI: Stopped Spark web UI at http://192.168.8.186:4040
25/08/08 21:59:10 INFO MapOutputTrackerMasterEndpoint: MapOutputTrackerMasterEndpoint stopped!
25/08/08 21:59:10 INFO MemoryStore: MemoryStore started with capacity 434.4 MiB
25/08/08 21:59:10 INFO MemoryStore: MemoryStore cleared
25/08/08 21:59:10 INFO BlockManager: BlockManager stopped
25/08/08 21:59:10 INFO BlockManagerMaster: BlockManagerMaster stopped
25/08/08 21:59:10 INFO OutputCommitCoordinator$OutputCommitCoordinatorEndpoint: OutputCommitCoordinator stopped!
25/08/08 21:59:10 INFO SparkContext: Successfully stopped SparkContext (Uptime: 11703 ms)
SparkSession stopped
Hello from non-daemon thread
25/08/08 21:59:14 WARN SparkLivenessDriverPlugin: SparkContext is stopped, will terminate Driver JVM after 30 seconds.
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
Hello from non-daemon thread
25/08/08 21:59:44 INFO ShutdownHookManager: Shutdown hook called
25/08/08 21:59:44 INFO ShutdownHookManager: Deleting directory /private/var/folders/kz/qv5g7w5s1rgb_9d4mpym2v1h0000gn/T/spark-7ebb23b9-d4dd-4048-8d8d-52eacf0f3f7c
25/08/08 21:59:44 INFO ShutdownHookManager: Deleting directory /private/var/folders/kz/qv5g7w5s1rgb_9d4mpym2v1h0000gn/T/spark-0a9e9a22-bde2-4a0c-a99e-63fcd075c66d
<JVM exited>
```

Same result can be reproduced on K8s cluster mode, while YARN cluster mode does not have
such issue, driver JVM will exited immediately once SparkContext is stopped.
