"""Offline threshold analysis. No SDK, images, templates or invented real-world results."""
import argparse
import csv
import json
import math
from pathlib import Path
from statistics import mean

def read_trials(path):
    with open(path, encoding="utf-8-sig", newline="") as stream:
        reader=csv.DictReader(stream)
        required={"trial_id","same_person","similarity","liveness"}
        if not required.issubset(reader.fieldnames or []):raise ValueError("Required CSV columns: "+", ".join(sorted(required)))
        rows=[];seen=set()
        for line,row in enumerate(reader,2):
            if not row["trial_id"] or row["trial_id"] in seen:raise ValueError(f"Line {line}: trial_id must be non-empty and unique")
            seen.add(row["trial_id"])
            if row["same_person"] not in ("0","1"):raise ValueError(f"Line {line}: same_person must be 0 or 1")
            try:score=float(row["similarity"]);live=float(row["liveness"])
            except (TypeError,ValueError):raise ValueError(f"Line {line}: invalid score")
            if not all(math.isfinite(v) and 0<=v<=1 for v in (score,live)):raise ValueError(f"Line {line}: scores must be finite and between 0 and 1")
            latency=None
            if row.get("latency_ms","").strip():
                latency=float(row["latency_ms"])
                if not math.isfinite(latency) or latency<0:raise ValueError(f"Line {line}: invalid latency")
            rows.append({"same_person":row["same_person"]=="1","similarity":score,"liveness":live,"latency_ms":latency})
    if not rows:raise ValueError("No trial observations in this file")
    return rows

def evaluate(rows,threshold,live_threshold=.7):
    if not all(math.isfinite(v) and 0<=v<=1 for v in (threshold,live_threshold)):raise ValueError("Invalid threshold")
    genuine=[r for r in rows if r["same_person"]];impostor=[r for r in rows if not r["same_person"]]
    accepted=lambda r:r["similarity"]>threshold and r["liveness"]>live_threshold
    false_accepts=sum(accepted(r) for r in impostor);false_rejects=sum(not accepted(r) for r in genuine)
    latencies=sorted(r["latency_ms"] for r in rows if r["latency_ms"] is not None)
    return {"identify_threshold":threshold,"liveness_threshold":live_threshold,"genuine_trials":len(genuine),"impostor_trials":len(impostor),"false_accepts":false_accepts,"false_rejects":false_rejects,"FAR":false_accepts/len(impostor) if impostor else None,"FRR":false_rejects/len(genuine) if genuine else None,"mean_processing_ms":mean(latencies) if latencies else None,"p95_processing_ms":latencies[max(0,math.ceil(.95*len(latencies))-1)] if latencies else None}

def main():
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument("csv");parser.add_argument("--thresholds",default="0.6,0.7,0.8,0.9");parser.add_argument("--liveness",type=float,default=.7);parser.add_argument("--output",default="evaluation-output/report.json");args=parser.parse_args()
    try:
        rows=read_trials(args.csv);report={"observations":len(rows),"comparison":"strictly greater than both thresholds, matching RecognitionPolicy", "scope":"Offline score analysis, not an end-to-end biometric benchmark or evaluation of the three-frame stabilizer", "thresholds":[evaluate(rows,float(t),args.liveness) for t in args.thresholds.split(",")]}
    except (OSError,ValueError) as error:parser.error(str(error))
    output=Path(args.output);output.parent.mkdir(parents=True,exist_ok=True);output.write_text(json.dumps(report,indent=2),encoding="utf-8");print(f"Report saved: {output} ({len(rows)} observations)")
if __name__=="__main__":main()
