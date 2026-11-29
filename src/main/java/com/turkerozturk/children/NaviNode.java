/*
 * This file is part of the SweetCherry project.
 * Please refer to the project's README.md file for additional details.
 * https://github.com/turkerozturk/SweetCherry
 *
 * Copyright (c) 2024 Turker Ozturk
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/gpl-3.0.en.html>.
 */
package com.turkerozturk.children;

import com.turkerozturk.helpers.NodeIcon;


/**
 * This record is to store minimal data of node data, to be used in navigational purposes.
 * @param nodeId
 * @param name
 * @param nodeIcon
 * @param hasChildren
 * @param titleColorAsHtmlHex
 * @param isReadOnly
 * @param boldnessBit
 * @param sequence
 * @param prevSiblingNodeId
 * @param nextSiblingNodeId
 */
public record NaviNode(long nodeId,
                       String name,
                       NodeIcon nodeIcon,
                       boolean hasChildren,
                       String titleColorAsHtmlHex,
                       boolean isReadOnly,
                       boolean boldnessBit,
                       int sequence,

                       Long prevSiblingNodeId,

                       Long nextSiblingNodeId,
                       boolean excludedFromSearch,
                       boolean bookmarked,
                       boolean hasTags,
                       String tags,
                       String displayId, String displayDate, boolean shared, boolean sharedMaster, long titleBits
                       ) {
    public String getTitleStyleCss() { return com.turkerozturk.node.NodeTitleStyles.css(titleBits); }
    public NaviNode(long nodeId,String name,NodeIcon nodeIcon,boolean hasChildren,String titleColorAsHtmlHex,
            boolean isReadOnly,boolean boldnessBit,int sequence,Long prevSiblingNodeId,Long nextSiblingNodeId,
            boolean excludedFromSearch,boolean bookmarked,boolean hasTags,String tags,String displayId,String displayDate,
            boolean shared,boolean sharedMaster) {
        this(nodeId,name,nodeIcon,hasChildren,titleColorAsHtmlHex,isReadOnly,boldnessBit,sequence,prevSiblingNodeId,nextSiblingNodeId,
                excludedFromSearch,bookmarked,hasTags,tags,displayId,displayDate,shared,sharedMaster,0L);
    }
    public NaviNode(long nodeId,String name,NodeIcon nodeIcon,boolean hasChildren,String titleColorAsHtmlHex,
            boolean isReadOnly,boolean boldnessBit,int sequence,Long prevSiblingNodeId,Long nextSiblingNodeId,
            boolean excludedFromSearch,boolean bookmarked,boolean hasTags,String tags) {
        this(nodeId,name,nodeIcon,hasChildren,titleColorAsHtmlHex,isReadOnly,boldnessBit,sequence,prevSiblingNodeId,nextSiblingNodeId,excludedFromSearch,bookmarked,hasTags,tags,"","",false,false);
    }
    public NaviNode(long nodeId,String name,NodeIcon nodeIcon,boolean hasChildren,String titleColorAsHtmlHex,
            boolean isReadOnly,boolean boldnessBit,int sequence,Long prevSiblingNodeId,Long nextSiblingNodeId,
            boolean excludedFromSearch,boolean bookmarked,boolean hasTags) {
        this(nodeId,name,nodeIcon,hasChildren,titleColorAsHtmlHex,isReadOnly,boldnessBit,sequence,prevSiblingNodeId,nextSiblingNodeId,excludedFromSearch,bookmarked,hasTags,"");
    }
    public NaviNode(long nodeId,String name,NodeIcon nodeIcon,boolean hasChildren,String titleColorAsHtmlHex,
            boolean isReadOnly,boolean boldnessBit,int sequence,Long prevSiblingNodeId,Long nextSiblingNodeId,
            boolean excludedFromSearch,boolean bookmarked) {
        this(nodeId,name,nodeIcon,hasChildren,titleColorAsHtmlHex,isReadOnly,boldnessBit,sequence,prevSiblingNodeId,nextSiblingNodeId,excludedFromSearch,bookmarked,false);
    }
    public NaviNode(long nodeId,String name,NodeIcon nodeIcon,boolean hasChildren,String titleColorAsHtmlHex,
            boolean isReadOnly,boolean boldnessBit,int sequence,Long prevSiblingNodeId,Long nextSiblingNodeId) {
        this(nodeId,name,nodeIcon,hasChildren,titleColorAsHtmlHex,isReadOnly,boldnessBit,sequence,prevSiblingNodeId,nextSiblingNodeId,false,false);
    }
}
