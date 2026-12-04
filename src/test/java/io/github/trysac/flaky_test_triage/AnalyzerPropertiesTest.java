package io.github.trysac.flaky_test_triage;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;

/** Property tests: the analyzer accepts any text and keeps findings ordered. */
class AnalyzerPropertiesTest {
  @Property
  void neverThrowsAndKeepsLinesOrdered(@ForAll String source) {
    List<Finding> findings = Analyzer.analyze("ATest.java", source);
    for (int i = 1; i < findings.size(); i++) {
      assertTrue(findings.get(i - 1).line() <= findings.get(i).line());
    }
  }

  @Property
  void sameInputGivesSameOutput(@ForAll String source) {
    assertTrue(
        Reporter.json(Analyzer.analyze("ATest.java", source))
            .equals(Reporter.json(Analyzer.analyze("ATest.java", source))));
  }
}
