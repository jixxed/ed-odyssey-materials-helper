/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package nl.jixxed.eliteodysseymaterials.templates.other.communitygoal;

import io.fair_acc.chartfx.axes.AxisLabelOverlapPolicy;
import io.fair_acc.chartfx.axes.spi.DefaultNumericAxis;
import io.fair_acc.chartfx.renderer.spi.AbstractRendererXY;
import io.fair_acc.chartfx.ui.HiddenSidesPane;
import io.fair_acc.dataset.DataSet;
import io.fair_acc.dataset.events.ChartBits;
import javafx.scene.Node;
import javafx.util.StringConverter;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.domain.ApplicationState;
import nl.edomh.core.domain.BandComparator;
import nl.edomh.core.persistence.commander.model.CommunityGoalModel;
import nl.edomh.core.persistence.commander.model.query.QCommunityGoalModel;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.cg.ReportModels;
import nl.edomh.ui.shared.templates.destroyables.DestroyableChart;
import nl.edomh.ui.shared.templates.destroyables.DestroyableHBox;
import nl.edomh.ui.shared.templates.destroyables.DestroyableTemplate;

import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

@Slf4j
public class BandChart extends DestroyableHBox implements DestroyableTemplate {

    Map<String, Dataset> datasets = new HashMap<>();
    private DestroyableChart chart;
    private TimeNumericAxis xAxis;
    private DefaultNumericAxis yAxis;

    public BandChart() {
        initComponents();
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("community-goal-band-chart");
        // prepare axis
        xAxis = new TimeNumericAxis("time", "iso");
        xAxis.setOverlapPolicy(AxisLabelOverlapPolicy.SKIP_ALT);
        xAxis.setAutoRangeRounding(false);
        xAxis.setTimeAxis(true);
        xAxis.getStyleClass().add("time-axis");
        xAxis.nameProperty().bind(LocaleService.getStringBinding("community.goal.band.chart.xaxis"));
        xAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number object) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("LLL d");
                LocalDateTime instant = LocalDateTime.ofInstant(Instant.ofEpochMilli(object.longValue()), ZoneId.systemDefault());
                return formatter.format(instant);
            }

            @Override
            public Number fromString(String string) {
                return Instant.parse(string).toEpochMilli();
            }
        });
        yAxis = new DefaultNumericAxis("value", "points");
        yAxis.getStyleClass().add("y-axis");

        chart = new DestroyableChart(xAxis, yAxis);
        // Add renderers to chart

        //prevent empty menu popout
        final HiddenSidesPane hiddenSidePane = chart.getPlotArea();
        hiddenSidePane.setTriggerDistance(0);


        XIndicatorLine indicatorLine = chart.register(new XIndicatorLine(chart, xAxis, 0));
        LineTooltip lineTooltip = chart.register(new LineTooltip(chart));
        chart.getPlugins().add(indicatorLine);
        chart.getPlugins().add(lineTooltip);
        indicatorLine.chartProperty().set(chart);
        lineTooltip.chartProperty().set(chart);

        this.getNodes().add(chart);
        this.setVisible(false);
        this.setManaged(false);
    }

    public void update(ReportModels.CommunityGoalReport report) {
        try {
            List<String> previouslyEnabledBands = visibleBands();
            datasets.values().forEach(Dataset::clearData);

            BandComparator bandComparator = new BandComparator();
            report.hourlyData().forEach(data -> {
                List<ReportModels.BandMax> max = data.bandMax().stream().sorted(bandComparator.reversed()).toList();
                long previous = 0;
                for (int i = 0; i < max.size(); i++) {
                    ReportModels.BandMax bandMax = max.get(i);
                    var x = data.hourUtc().toEpochMilli();
                    Dataset dataset = datasets.computeIfAbsent(bandMax.band(), (band) -> this.create(report.cgid(), band, BandDataSetRenderer::new, previouslyEnabledBands));
                    long bandMaxVal = Math.max(previous, bandMax.max());
                    dataset.dataSet.add(x, previous, bandMaxVal);
                    previous = bandMaxVal;
                }
            });
            Dataset myContribution = datasets.computeIfAbsent("My progress", (band) -> this.create(report.cgid(), band, ProgressDataSetRenderer::new, previouslyEnabledBands));
            myContribution.dataSet.getStyleClasses().add("dataset-progress");
            AtomicLong progress = new AtomicLong(-1);
            AtomicLong lastTimestampEntry = new AtomicLong(-1);
            AtomicReference<CommunityGoalModel> lastModel = new AtomicReference<>();

            LocalDateTime expiry = LocalDateTime.parse(report.metadata().get("expiry").toString(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")).plusHours(2);
            ApplicationState.getInstance().getPreferredCommander().ifPresent(_ -> {//database must be initialized with a commander
                new QCommunityGoalModel()
                        .cgid.eq((int) report.cgid())
                        .timestamp.le(expiry)
                        .orderBy("timestamp")
                        .findStream()
                        .forEach(model -> {
                            lastModel.set(model);

                            if (model.getPlayerContribution().longValue() > progress.get()) { // remove duplicates
                                progress.set(model.getPlayerContribution().longValue());
                                long timestampMilli = model.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli();
                                lastTimestampEntry.set(timestampMilli);
                                myContribution.dataSet.add(
                                        timestampMilli,
                                        model.getPlayerContribution().longValue(),
                                        model.getPlayerContribution().longValue()
                                );
                            }
                        });
                CommunityGoalModel last = lastModel.get();
                if (last != null) {
                    long lastTimestamp = last.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli();
                    if (lastTimestampEntry.get() < lastTimestamp) {

                        long timestampMilli = Math.min(Instant.now().toEpochMilli(), expiry.toInstant(ZoneOffset.UTC).toEpochMilli());
                        long lastContribution = last.getPlayerContribution().longValue();
                        myContribution.dataSet.add(timestampMilli, lastContribution, lastContribution);
                    }
                }
            });

            chart.getPlugins().removeIf(plugin -> plugin instanceof TierIndicator);

            for (var unlock : report.tierUnlocks()) {
                try{
                    TierIndicator tierLine = new TierIndicator(xAxis, unlock.tier(), unlock.earliestOccurrence().toEpochMilli());
                    chart.getPlugins().addFirst(tierLine);
                } catch (Exception exception) {
                    //failed to add tierline?
                }
            }
            chart.fireInvalidated(() -> Arrays.stream(ChartBits.values()).mapToInt(ChartBits::getAsInt).reduce(0, (a, b) -> a | b));

            boolean emptyDataset = !report.hourlyData().isEmpty() && report.hourlyData().size() != 1;
            this.setVisible(emptyDataset);
            this.setManaged(emptyDataset);

        } catch (Exception exception) {
//            log.error("error updating the band chart", exception);
        }
    }

    private List<String> visibleBands() {
        if (datasets.isEmpty()) {
            return null;
        }
        return datasets.values().stream()
                .filter(dataset -> dataset.getRenderer().getDatasetNodes().stream().anyMatch(Node::isVisible))
                .map(dataset -> dataset.dataSet.getName())
                .toList();
    }

    private Dataset create(long cgid, String band, Function<DataSet, AbstractRendererXY<?>> rendererFunction, List<String> previouslyEnabledBands) {
        BandDataSet dataSet = new BandDataSet(band);
        if (band.contains("top")) {
            dataSet.nameProperty().bind(LocaleService.getStringBinding("community.goal.band.chart.top", band.replace("top", "")));
        } else if (band.contains("%")) {
            dataSet.nameProperty().bind(LocaleService.getStringBinding("community.goal.band.chart.percent", band.replace("%", "")));
        } else {
            dataSet.nameProperty().bind(LocaleService.getStringBinding("community.goal.band.chart.mycontribution"));
        }
        AbstractRendererXY<?> renderer = rendererFunction.apply(dataSet);

        if (previouslyEnabledBands == null) {//first render, set defaults
            Long currentBand = ApplicationState.getInstance().getPreferredCommander().map(_ -> {//database must be initialized with a commander
                Optional<CommunityGoalModel> communityGoalModel = new QCommunityGoalModel()
                        .cgid.eq((int) cgid)
                        .orderBy()
                        .timestamp.desc()
                        .setMaxRows(1)
                        .findOneOrEmpty();
                Long currentBandValue = communityGoalModel
                        .map(CommunityGoalModel::getPlayerPercentileBand)
                        .map(BigInteger::longValue)
                        .orElse(-1L);
                return currentBandValue;
            }).orElse(100L);
            if (band.equals("25%") && (currentBand > 25 || currentBand == -1)) {
                renderer.getDatasetNodes().forEach(dataSetNode -> dataSetNode.setVisible(false));
            }
            if (band.equals("10%") && (currentBand > 10 || currentBand == -1)) {
                renderer.getDatasetNodes().forEach(dataSetNode -> dataSetNode.setVisible(false));
            }
            if ((band.startsWith("top")) && (currentBand > 0 || currentBand == -1)) {
                renderer.getDatasetNodes().forEach(dataSetNode -> dataSetNode.setVisible(false));
            }
        } else if (!previouslyEnabledBands.contains(band)) {//subsequent render, set previous selected
            renderer.getDatasetNodes().forEach(dataSetNode -> dataSetNode.setVisible(false));
        }

        renderer.getAxes().setAll(xAxis, yAxis);
        chart.getRenderers().add(renderer);
        return new Dataset(dataSet, renderer, yAxis);
    }


    @Getter
    @AllArgsConstructor
    private class Dataset {
        private final BandDataSet dataSet;
        private final AbstractRendererXY<?> renderer;
        private final DefaultNumericAxis yAxis;

        public void clearData() {
            dataSet.clearData();
        }
    }
}
