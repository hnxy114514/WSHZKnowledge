package com.lizard.hsknowledge;
import org.json.JSONArray;
public class ReviewEvidenceTest {
    public static void main(String[] args) throws Exception {
        int[] edges={1,3,7,14,30};
        for(int i=0;i<edges.length;i++) if(ReviewEvidence.bucket(edges[i])!=i || ReviewEvidence.bucket(edges[i]+1)!=i+1) throw new AssertionError();
        JSONArray data=new JSONArray();
        if(ReviewEvidence.add(data,0,5,false,true) || ReviewEvidence.add(data,3,1,false,false) || ReviewEvidence.describe(data).contains("%")) throw new AssertionError();
        for(int q:new int[]{1,3,5}) ReviewEvidence.add(data,2,q,false,true);
        ReviewEvidence.add(data,2,5,true,true);
        String text=ReviewEvidence.describe(new JSONArray(data.toString()));
        if(!text.contains("自评认识 1/3") || !text.contains("选择答对 1/1") || !text.contains("模糊 1")) throw new AssertionError(text);
        System.out.println("ReviewEvidenceTest: PASS");
    }
}
