java -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data  
Result:
flow rows=449,905 revenue=4072992.59 max buffered=288 wall=14,675 ms peak heap=163 MB

java -cp target/classes edu.itc.salesreport.ingest.FlowIngestion unbounded data
Result:
unbounded rows=449,905 revenue=4072992.59 max buffered=330,704 wall=4,718 ms peak heap=314 MB

java -Xmx48m -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data
Result:

flow rows=449,905 revenue=4072992.59 max buffered=288 wall=4,355 ms peak heap=45 MB

java -Xmx48m -cp target/classes edu.itc.salesreport.ingest.FlowIngestion unbounded data
Result:

java -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data (with 1024 and 16 BATCH)
Result:
flow rows=449,905 revenue=4072992.59 max buffered=1,040 wall=75,027 ms peak heap=162 MB
